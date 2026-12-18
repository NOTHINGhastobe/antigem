//go:build !windows && !android

package devicelink

import (
	"bytes"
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
