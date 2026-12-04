command -v sshd >/dev/null || pkg install openssh
if [ ! -s ~/.ssh/authorized_keys ]; then
  echo 'Paste the public key of your SSH client'
  IFS= read -r key
  umask 077
  mkdir -p ~/.ssh
  tmp=$(mktemp)
  printf '%s\n' "$key" > "$tmp"
  ssh-keygen -lf "$tmp" && cat "$tmp" >> ~/.ssh/authorized_keys || exit 1
  rm "$tmp"
fi
ssh-keygen -A
echo "SSH/SFTP user $(whoami), port 8022. Ctrl-C stops this server."
exec sshd -D -e -p 8022 -o AuthenticationMethods=publickey -o PasswordAuthentication=no -o AllowTcpForwarding=no
