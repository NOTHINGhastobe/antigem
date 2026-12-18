//go:build !windows && !android

package devicelink

import (
	"bufio"
	"crypto/ecdsa"
	"crypto/elliptic"
	"crypto/rand"
	"crypto/sha256"
	"crypto/x509"
	"encoding/hex"
	"errors"
	"fmt"
	"io"
	"os"
	"path/filepath"
	"strconv"
	"strings"
	"time"
)

func operatorKey(dir, action string) (*ecdsa.PrivateKey, error) {
	path := filepath.Join(dir, "installation.p256")
	info, err := os.Lstat(path)
	if err == nil && (!info.Mode().IsRegular() || !owned(info) || info.Mode().Perm() != 0600) {
		return nil, errStorage
	}
	if action == "load" {
		if err != nil || info.Size() > 512 {
			return nil, errStorage
		}
		b, err := os.ReadFile(path)
		if err != nil {
			return nil, errStorage
		}
		defer clear(b)
		key, err := x509.ParseECPrivateKey(b)
		if err != nil || key.Curve != elliptic.P256() {
			return nil, errStorage
		}
		return key, nil
	}
	if !(action == "create" && errors.Is(err, os.ErrNotExist) || action == "RESET" && err == nil) {
		return nil, errStorage
	}
	key, err := ecdsa.GenerateKey(elliptic.P256(), rand.Reader)
	if err != nil {
		return nil, errStorage
	}
	der, err := x509.MarshalECPrivateKey(key)
	if err != nil {
		return nil, errStorage
	}
	defer clear(der)
	f, err := os.CreateTemp(dir, ".identity-")
	if err != nil {
		return nil, errStorage
	}
	defer os.Remove(f.Name())
	if _, err = f.Write(der); err == nil {
		err = f.Sync()
	}
	if f.Close() != nil || err != nil || os.Rename(f.Name(), path) != nil || syncDirectory(dir) != nil {
		return nil, errStorage
	}
	return key, nil
}

func runConsole(o Options, dir string, input io.Reader, out io.Writer) error {
	in := bufio.NewScanner(input)
	in.Buffer(make([]byte, 2048), 2048)
	fmt.Fprintln(out, "Use a private terminal without recording. Enter load, create or RESET. RESET replaces this installation identity and requires new pairings.")
	if !in.Scan() {
		return nil
	}
	key, err := operatorKey(dir, in.Text())
	if err != nil {
		return err
	}
	pub, err := x509.MarshalPKIXPublicKey(&key.PublicKey)
	if err != nil {
		return err
	}
	fmt.Fprintln(out, "Local device name:")
	if !in.Scan() {
		return nil
	}
	e, err := openEnrollment(o, hex.EncodeToString(pub), in.Text())
	if err != nil {
		return err
	}
	fmt.Fprintln(out, "Local", e.name, e.id)
	fmt.Fprintln(out, "invite [guest expiry Unix seconds], review CODE, accept ID, approve ID, complete CODE, cancel, list, rename ID NAME, pause/resume/revoke/forget ID, quit")
	fmt.Fprintln(out, "allow-status ID, deny-status ID, permissions. Allow persists access to connection age and TLS resume status only for this profile and peer.")
	var review pairResult
	for in.Scan() {
		action, arg, _ := strings.Cut(in.Text(), " ")
		q := pairRequest{Action: action}
		switch action {
		case "allow-status", "deny-status":
			if err := operatorStatus(e.pins, arg, action == "allow-status"); err != nil {
				fmt.Fprintln(out, err)
			} else {
				fmt.Fprintln(out, "OK")
			}
			continue
		case "permissions":
			p, err := loadPolicy(e.pins, true)
			if err != nil {
				fmt.Fprintln(out, err)
				continue
			}
			fmt.Fprintln(out, "Persistent connection diagnostics grants", len(p.grants))
			for _, g := range p.grants {
				fmt.Fprintln(out, g.Peer)
			}
			continue
		case "quit":
			return nil
		case "invite":
			if arg != "" {
				q.Guest, err = strconv.ParseInt(arg, 10, 64)
				if err != nil || q.Guest <= 0 {
					fmt.Fprintln(out, "Invalid expiry")
					continue
				}
			}
		case "review", "complete":
			q.Token = arg
		case "accept", "approve":
			q.Peer = arg
			q.Decision = review.Decision
		case "rename":
			q.Peer, q.Name, _ = strings.Cut(arg, " ")
		case "pause", "resume", "revoke", "forget":
			q.Peer = arg
		case "list", "cancel":
		default:
			fmt.Fprintln(out, "Unknown action")
			continue
		}
		r, err := e.step(q)
		if err == nil && r.Sign != "" {
			digest := sha256.Sum256([]byte(r.Sign))
			sig, signErr := ecdsa.SignASN1(rand.Reader, key, digest[:])
			if signErr != nil {
				return errStorage
			}
			r, err = e.step(pairRequest{Action: "signed", Signature: hex.EncodeToString(sig)})
		}
		if err != nil {
			fmt.Fprintln(out, err)
			continue
		}
		if r.Decision != "" {
			review = r
			fmt.Fprintf(out, "Local %q %s (%s)\nRemote %q %s\nRequester to host. No permissions. Guest expiry %d (0 means permanent). Compare both fingerprints before confirming.\n", e.name, e.id, r.Direction, r.Name, r.Remote, r.Guest)
		} else if r.Token != "" {
			fmt.Fprintln(out, "Private code, expires at Unix time", r.Until)
			fmt.Fprintln(out, r.Token)
		} else {
			fmt.Fprintln(out, "OK")
			for _, p := range r.Peers {
				fmt.Fprintf(out, "%q %s %s expiry %d\n", p.Alias, p.ID, p.State, p.Guest)
			}
		}
	}
	return in.Err()
}

func privateRoots(args []string) bool {
	for _, dir := range args[:2] {
		info, err := os.Lstat(dir)
		canonical, e := filepath.EvalSymlinks(dir)
		if err != nil || e != nil || canonical != dir || !filepath.IsAbs(dir) || !info.IsDir() ||
			!owned(info) || info.Mode().Perm() != 0700 {
			return false
		}
	}
	if strings.HasPrefix(args[0]+"/", args[1]+"/") || strings.HasPrefix(args[1]+"/", args[0]+"/") {
		return false
	}

	return true
}
func (r *Runtime) serveOperator() error {
	dir := r.opts.Identity
	if !privateRoots([]string{r.opts.State, dir}) {
		return errStorage
	}
	lease, err := acquire(Options{State: dir, Profile: "identity"})
	if err != nil {
		return errStorage
	}
	r.identityLock = lease
	n, err := r.operatorListener("")
	if err != nil {
		return err
	}
	// Re-read the same protected identity at expiry. A changed or inaccessible
	// credential stops this owner instead of silently changing installations.
	r.workers.Go(func() {
		for {
			timer := time.NewTimer(time.Until(n.cert.Leaf.NotAfter))
			select {
			case <-r.ctx.Done():
				timer.Stop()
				return
			case <-timer.C:
				r.disable()
				next, err := r.operatorListener(n.pins.local)
				if err != nil {
					r.cancel()
					return
				}
				n = next
			}
		}
	})
	return nil
}

func (r *Runtime) operatorListener(expected string) (*network, error) {
	dir := r.opts.Identity
	key, err := operatorKey(dir, "load")
	if err != nil {
		return nil, err
	}
	public, _ := x509.MarshalPKIXPublicKey(&key.PublicKey)
	pins := newPinStore(r.opts, fingerprint(public))
	if expected != "" && pins.local != expected {
		return nil, errChanged
	}
	if _, err = pins.read(); err != nil {
		return nil, err
	}
	p, err := propose()
	if err != nil {
		return nil, err
	}
	sum := sha256.Sum256([]byte(p.message()))
	sig, err := ecdsa.SignASN1(rand.Reader, key, sum[:])
	if err != nil {
		return nil, errStorage
	}
	cert, err := p.certificate(pins, public, sig)
	if err != nil {
		return nil, err
	}
	return r.activate(cert, pins, r.opts.Fallback)
}
