// Package devicelink owns the optional Link lifetime within the existing bridge.
package devicelink

import (
	"errors"
	"net/netip"
	"path/filepath"
	"strconv"
	"strings"

	"github.com/google/uuid"
)

type Mode string

const (
	Full     Mode = "full"
	LinkOnly Mode = "link-only"
	Headless Mode = "headless"
)

type Options struct {
	Mode     Mode
	Identity string
	Fallback bool
	Managed  bool
	IPC      bool
	Report   bool
	State    string
	Profile  string
	Bind     netip.AddrPort
	Agents   map[string]bool
}

var errOptions = errors.New("invalid Device Link options; see --help")

func (o Options) valid() bool {
	id, err := uuid.Parse(o.Profile)
	addr := o.Bind.Addr().Unmap()
	return (o.Identity == "" && !o.Fallback || o.Mode == Headless && filepath.IsAbs(o.Identity)) && !o.Bind.Addr().Is4In6() && o.Managed && (!o.IPC || o.Mode == LinkOnly) && (o.Mode == Full || o.Mode == LinkOnly || o.Mode == Headless) &&
		(o.Mode == Headless) == (o.Agents != nil) && err == nil && id != uuid.Nil && id.String() == o.Profile &&
		filepath.IsAbs(o.State) && filepath.Dir(o.State) != o.State && filepath.Clean(o.State) == o.State &&
		o.Bind.Port() != 0 && (addr.IsLoopback() || addr.IsGlobalUnicast() || addr.IsLinkLocalUnicast())
}

// Parse runs before config discovery or writing state. Legacy launches retain their original parser.
// Linked launches accept only known bridge flags and literal loopback agent endpoints.
func Parse(args []string, bind, port string) (Options, []string, error) {
	o := Options{Mode: Full}
	var legacy []string
	seen := map[string]bool{}
	for i := 0; i < len(args); i++ {
		arg := args[i]
		name, value, equals := strings.Cut(arg, "=")
		switch name {
		case "--link-tcp":
			if equals || seen[name] {
				return o, nil, errOptions
			}
			o.Fallback = true
		case "--link-ipc":
			if equals || seen[name] {
				return o, nil, errOptions
			}
			o.IPC = true
		case "--link-only", "--headless", "--link-managed", "--mode-json":
			if equals || seen[name] {
				return o, nil, errOptions
			}
			if name == "--mode-json" {
				o.Report = true
			} else {
				if o.Managed {
					return o, nil, errOptions
				}
				o.Managed = true
				if name == "--link-only" {
					o.Mode = LinkOnly
				}
				if name == "--headless" {
					o.Mode = Headless
				}
			}
		case "--link-profile", "--link-state", "--link-bind", "--headless-agents", "--link-identity":
			if !equals {
				i++
				if i >= len(args) {
					return o, nil, errOptions
				}
				value = args[i]
			}
			if seen[name] || value == "" || strings.HasPrefix(value, "-") {
				return o, nil, errOptions
			}
			switch name {
			case "--link-identity":
				o.Identity = value
			case "--link-profile":
				o.Profile = value
			case "--link-state":
				o.State = filepath.Clean(value)
			case "--link-bind":
				addr, err := netip.ParseAddrPort(value)
				if err != nil {
					return o, nil, errOptions
				}
				o.Bind = addr
			case "--headless-agents":
				o.Agents = map[string]bool{}
				if value != "none" {
					for _, agent := range strings.Split(value, ",") {
						switch agent {
						case "agy", "claude", "codex", "opencode", "dsh":
						default:
							return o, nil, errOptions
						}
						if o.Agents[agent] {
							return o, nil, errOptions
						}
						o.Agents[agent] = true
					}
				}
			}
		default:
			if strings.HasPrefix(name, "--link-") || strings.HasPrefix(name, "--headless") {
				return o, nil, errOptions
			}
			legacy = append(legacy, arg)
			continue
		}
		seen[name] = true
	}
	if !o.Managed {
		if len(seen) > 0 && (!o.Report || len(seen) != 1 || len(legacy) != 0) {
			return o, nil, errOptions
		}
		return o, legacy, nil
	}
	if !o.valid() {
		return o, nil, errOptions
	}
	if o.Mode == LinkOnly {
		if len(legacy) > 0 {
			return o, nil, errOptions
		}
		return o, nil, nil
	}
	if bind == "" {
		bind = "127.0.0.1"
	}
	if port == "" {
		port = "1234"
	}
	hubPort := "1235"
	for i := 0; i < len(legacy); i++ {
		flag, v, inline := strings.Cut(legacy[i], "=")
		switch flag {
		case "--no-telemetry", "--no-proxy-headers", "--no-agy-patch", "--force", "-f":
			if inline {
				return o, nil, errOptions
			}
			continue
		case "--no-hub", "--no-claude", "--no-codex", "--no-opencode", "--no-dsh":
			if inline || o.Mode == Headless {
				return o, nil, errOptions
			}
			continue
		case "--bind", "--port", "--hub-port", "--dir", "--bin", "--claude-bin", "--codex-bin", "--opencode-bin", "--dsh-bin", "--tz", "--tz-offset":
		default:
			return o, nil, errOptions
		}
		if !inline {
			i++
			if i >= len(legacy) {
				return o, nil, errOptions
			}
			v = legacy[i]
		}
		if v == "" || strings.HasPrefix(v, "--") {
			return o, nil, errOptions
		}
		switch flag {
		case "--bind":
			bind = v
		case "--port":
			port = v
		case "--hub-port":
			hubPort = v
		case "--tz-offset":
			if _, err := strconv.Atoi(v); err != nil {
				return o, nil, errOptions
			}
		}
	}
	ip, err := netip.ParseAddr(bind)
	if err != nil || !ip.IsLoopback() || ip.Zone() != "" {
		return o, nil, errors.New("linked bridge requires a loopback --bind")
	}
	p, err := strconv.ParseUint(port, 10, 16)
	h, herr := strconv.ParseUint(hubPort, 10, 16)
	if err != nil || herr != nil || p == 0 || h == 0 || p == h {
		return o, nil, errOptions
	}
	return o, legacy, nil
}
