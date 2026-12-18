//go:build !windows && !android

package devicelink

import (
	"bytes"
	"context"
	"os"
	"path/filepath"
	"strings"
	"testing"
)

func TestOperatorIdentityAndConsole(t *testing.T) {
	dir := t.TempDir()
	if _, err := operatorKey(dir, "load"); err == nil {
		t.Fatal("silent provisioning")
	}
	var out bytes.Buffer
	o := Options{Profile: "profile", State: t.TempDir()}
	if err := runConsole(o, dir, strings.NewReader("create\nHost\nlist\ninvite\ncancel\nquit\n"), &out); err != nil || !strings.Contains(out.String(), "Private code") {
		t.Fatal("operator flow")
	}
	a, err := operatorKey(dir, "load")
	if err != nil {
		t.Fatal(err)
	}
	if _, err = operatorKey(dir, "create"); err == nil {
		t.Fatal("replaced existing identity")
	}
	b, err := operatorKey(dir, "RESET")
	if err != nil || a.Equal(b) {
		t.Fatal("reset failed")
	}
	path := filepath.Join(dir, "installation.p256")
	if err = os.Chmod(path, 0644); err != nil {
		t.Fatal(err)
	}
	if _, err = operatorKey(dir, "load"); err == nil {
		t.Fatal("accepted exposed key")
	}
}

func TestOperatorListenerLifetime(t *testing.T) {
	o, _, err := Parse(append(args(t), "--headless", "--headless-agents=none", "--link-identity", t.TempDir(), "--link-tcp"), "", "")
	if err != nil {
		t.Fatal(err)
	}
	for _, dir := range []string{o.State, o.Identity} {
		if err = os.MkdirAll(dir, 0700); err != nil {
			t.Fatal(err)
		}
		if err = os.Chmod(dir, 0700); err != nil {
			t.Fatal(err)
		}
	}
	o.State, _ = filepath.EvalSymlinks(o.State)
	o.Identity, _ = filepath.EvalSymlinks(o.Identity)
	if _, err = operatorKey(o.Identity, "create"); err != nil {
		t.Fatal(err)
	}
	lock, err := acquire(o)
	if err != nil {
		t.Fatal(err)
	}
	ctx, cancel := context.WithCancel(t.Context())
	r := &Runtime{ctx: ctx, cancel: cancel, opts: o, lock: lock}
	defer r.Close()
	if err = r.serveOperator(); err != nil {
		t.Fatal(err)
	}
	if s := r.Status(); !s.PeerReady || !s.Fallback || s.Address != o.Bind.String() {
		t.Fatal(s)
	}
	if _, err = acquire(Options{State: o.Identity, Profile: "identity"}); err == nil {
		t.Fatal("operator key unlocked")
	}
	if _, err = r.operatorListener("wrong"); err != errChanged {
		t.Fatal(err)
	}
	r.Close()
	if r.Status().Bound {
		t.Fatal("listener retained")
	}
}
