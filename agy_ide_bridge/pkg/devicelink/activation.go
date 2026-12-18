package devicelink

import (
	"crypto/tls"
	"encoding/hex"
	"errors"
	"net/netip"
	"time"
)

func (r *Runtime) activate(cert tls.Certificate, pins pinStore, fallback bool) (*network, error) {
	if err := r.enable(); err != nil {
		return nil, errNetwork
	}
	r.mu.Lock()
	defer r.mu.Unlock()
	if r.net != nil || r.ctx.Err() != nil || r.udp == nil {
		return nil, errBusy
	}
	n, err := listen(r.ctx, r.udp, cert, pins, fallback)
	if err != nil {
		r.udp.Close()
		r.udp = nil
		return nil, err
	}
	r.net = n
	if r.opts.Mode != Headless {
		r.workers.Go(func() {
			timer := time.NewTimer(time.Until(cert.Leaf.NotAfter))
			defer timer.Stop()
			select {
			case <-n.ctx.Done():
			case <-timer.C:
				r.mu.Lock()
				if r.net == n {
					r.stopNetwork()
				}
				r.mu.Unlock()
			}
		})
	}
	return n, nil
}

func (r *Runtime) currentNetwork() *network {
	r.mu.Lock()
	defer r.mu.Unlock()
	return r.net
}

// Only the DL02 owner can activate the network. A new pairing scope cannot
// inherit a previous installation's transport key or live sessions.
func (s *ipcSession) link(q pairRequest) (pairResult, error) {
	r := s.runtime
	e := s.pairing
	out := pairResult{Local: e.id}
	n := r.currentNetwork()
	switch q.Action {
	case "prepare":
		if n != nil {
			return out, errBusy
		}
		p, err := propose()
		if err != nil {
			return out, err
		}
		s.proposal = p
		out.Sign = p.message()
		return out, nil
	case "listen":
		p := s.proposal
		s.proposal = nil
		sig, err := hex.DecodeString(q.Signature)
		if err != nil {
			return out, errChanged
		}
		pub, _ := hex.DecodeString(e.key)
		cert, err := p.certificate(e.pins, pub, sig)
		if err != nil {
			return out, err
		}
		n, err = r.activate(cert, e.pins, q.Fallback)
		if err != nil {
			return out, err
		}
		out.Address = n.bind.String()
		out.Fallback = n.tcp != nil
		return out, nil
	case "offline":
		s.proposal = nil
		r.disable()
		return out, nil
	case "connect", "connection", "disconnect":
		if n == nil || n.pins.local != e.id {
			return out, errNetwork
		}
		conn := n.lookup(q.Peer)
		if q.Action == "connect" {
			if conn != nil {
				return out, errBusy
			}
			addr, err := netip.ParseAddrPort(q.Address)
			if err != nil {
				return out, errNetwork
			}
			conn, err = n.dial(r.ctx, q.Peer, addr)
			if err != nil {
				for _, cause := range []error{errVersion, errCapability, errBusy, errChanged, errExpired, errStorage} {
					if errors.Is(err, cause) {
						return out, cause
					}
				}
				return out, errNetwork
			}
		}
		if conn == nil {
			return out, errNetwork
		}
		if q.Action == "disconnect" {
			if q.Generation != hex.EncodeToString(conn.generation[:]) {
				return out, errChanged
			}
			conn.cancel()
			return out, nil
		}
		if err := conn.validate(); err != nil {
			conn.cancel()
			return out, err
		}
		out.Remote = conn.peer.ID
		out.Transport = conn.path()
		out.Generation = hex.EncodeToString(conn.generation[:])
		out.Resumed = conn.resumed
		out.Until = conn.expires.Unix()
		return out, nil
	default:
		result, err := e.step(q)
		if n != nil && (q.Action == "revoke" || q.Action == "pause" || q.Action == "resume" || q.Action == "forget") {
			if conn := n.lookup(q.Peer); conn != nil {
				conn.cancel()
			}
		}
		return result, err
	}
}

func (n *network) ready() bool { return n.ctx.Err() == nil && time.Now().Before(n.cert.Leaf.NotAfter) }
