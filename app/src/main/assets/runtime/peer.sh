command -v ssh >/dev/null || pkg install openssh
read -rp 'Peer username@hostname: ' peer
[[ "$peer" =~ ^[a-zA-Z0-9_]+@[a-zA-Z0-9.-]+$ ]] || exit 1
echo 'Verify the peer host key fingerprint when connecting for the first time.'
exec ssh -p 8022 -o ClearAllForwardings=yes -o ForwardAgent=no "$peer" uptime
