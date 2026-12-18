//go:build !linux || android

package devicelink

// No console fallback on interactive app targets.
func Console([]string) int { return 2 }
