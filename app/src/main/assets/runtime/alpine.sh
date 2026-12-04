command -v proot-distro >/dev/null || pkg install proot-distro
if ! proot-distro login alpine -- /bin/true; then proot-distro install alpine; fi
exec proot-distro login alpine
