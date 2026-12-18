//go:build !windows

package devicelink

import (
	"context"
	"errors"
	"io"
	"net"
	"os"
	"path/filepath"
	"syscall"
	"time"

	"golang.org/x/sys/unix"
)

func owned(info os.FileInfo) bool {
	st, ok := info.Sys().(*syscall.Stat_t)
	return ok && int(st.Uid) == os.Geteuid()
}

func acquire(o Options) (*os.File, error) {
	info, err := os.Lstat(o.State)
	if err != nil || !info.IsDir() || !owned(info) || info.Mode().Perm()&0077 != 0 {
		return nil, errors.New("private Link state directory required")
	}
	f, err := os.OpenFile(filepath.Join(o.State, o.Profile+".lock"), os.O_CREATE|os.O_RDWR|unix.O_NOFOLLOW, 0600)
	if err != nil {
		return nil, err
	}
	if err = unix.Flock(int(f.Fd()), unix.LOCK_EX|unix.LOCK_NB); err != nil {
		f.Close()
		return nil, errors.New("Link owner busy or locking unavailable")
	}
	return f, nil
}

func dialOwner(ctx context.Context, o Options) (io.ReadWriteCloser, error) {
	path := filepath.Join(o.State, o.Profile+".sock")
	info, err := os.Lstat(path)
	if err != nil || !owned(info) || info.Mode()&os.ModeSocket == 0 {
		return nil, errors.New("private owner socket required")
	}
	d := net.Dialer{Timeout: 2 * time.Second}
	return d.DialContext(ctx, "unix", path)
}
