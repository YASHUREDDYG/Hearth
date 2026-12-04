command -v llama-cli >/dev/null || pkg install llama-cpp
if ! llama-cli --version >/dev/null 2>&1; then
  pkg install libc++
  llama-cli --version >/dev/null
fi
default="$HOME/models/SmolLM2-135M-Instruct-Q4_K_M.gguf"
if [ -r "$default" ]; then
  read -rp 'Model path (Enter for SmolLM2 135M): ' model
  model=${model:-$default}
else
  read -rp 'Absolute path to a GGUF chat model readable by Termux: ' model
fi
test -r "$model" || { echo 'Model file cannot be read'; exit 1; }
exec llama-cli -m "$model"
