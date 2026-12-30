"""Restrict a fresh test process to local Unix sockets. Fail closed if unavailable."""
import ctypes as c
import errno
import os
import socket
import sys
lib = c.CDLL("libseccomp.so.2")
lib.seccomp_init.restype = c.c_void_p
ctx = c.c_void_p(lib.seccomp_init(c.c_uint(0x7fff0000)))  # SCMP_ACT_ALLOW
if not ctx:
    raise RuntimeError("Cannot create filter")
class Comparison(c.Structure):
    _fields_ = [("arg", c.c_uint), ("op", c.c_int), ("value", c.c_uint64), ("unused", c.c_uint64)]
def check(status):
    if status < 0:
        raise OSError(-status, "Cannot restrict test process")
cmp = Comparison(0, 1, socket.AF_UNIX, 0)  # SCMP_CMP_NE
for name in (b"socket", b"socketpair"):
    nr = lib.seccomp_syscall_resolve_name(name)
    if nr < 0:
        raise RuntimeError("Unknown syscall")
    check(lib.seccomp_rule_add_array(ctx, 0x00050000 | errno.EPERM, nr, 1, c.byref(cmp)))
check(lib.seccomp_load(ctx))
lib.seccomp_release(ctx)
for domain in (socket.AF_INET, socket.AF_INET6):
    try:
        socket.socket(domain).close()
    except PermissionError:
        continue
    raise RuntimeError("Network restriction failed")
print("Confirmed IPv4 and IPv6 sockets are blocked for this process", flush=True)
os.execvp(sys.argv[1], sys.argv[1:])
