//go:build linux && !android

package devicelink

import (
	"fmt"
	"os"
	"path/filepath"
	"strings"

	"github.com/google/uuid"
)

// Separate offline operator invocation. Never ask the daemon for stdin or
// accept enrollment evidence in argv, redirected output or a public handler.
func Console(args []string) int {
	if len(args) != 3 || os.Geteuid() == 0 {
		return 2
	}
	id, err := uuid.Parse(args[2])
	if err != nil || id == uuid.Nil || id.String() != args[2] {
		return 2
	}
	for _, dir := range args[:2] {
		info, err := os.Lstat(dir)
		canonical, e := filepath.EvalSymlinks(dir)
		if err != nil || e != nil || canonical != dir || !filepath.IsAbs(dir) || !info.IsDir() ||
			!owned(info) || info.Mode().Perm() != 0700 {
			return 2
		}
	}
	if strings.HasPrefix(args[0]+"/", args[1]+"/") || strings.HasPrefix(args[1]+"/", args[0]+"/") {
		return 2
	}
	tty, err := os.OpenFile("/dev/tty", os.O_RDWR, 0)
	if err != nil {
		return 2
	}
	defer tty.Close()
	o := Options{Profile: id.String(), State: args[0]}
	lease, err := acquire(o)
	if err != nil {
		fmt.Fprintln(tty, "Stop the active owner first.")
		return 1
	}
	defer lease.Close()
	lock, err := acquire(Options{State: args[1], Profile: "identity"})
	if err != nil {
		return 1
	}
	defer lock.Close()
	if runConsole(o, args[1], tty, tty) != nil {
		fmt.Fprintln(tty, "Enrollment unavailable. Check the identity and private storage.")
		return 1
	}
	return 0
}
