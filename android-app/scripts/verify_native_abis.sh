#!/usr/bin/env bash
set -euo pipefail

if [ "$#" -lt 1 ]; then
  echo "Usage: $0 <apk-or-aab-path> [more paths...]" >&2
  exit 1
fi

python3 - "$@" <<'PYEOF'
import struct
import sys
import zipfile

PT_LOAD = 1
ELFCLASS32 = 1
ELFCLASS64 = 2
EM_386 = 3
EM_ARM = 40
EM_X86_64 = 62
EM_AARCH64 = 183
MIN_64BIT_ALIGN = 0x4000

def inspect_elf(data: bytes, entry_name: str, abi: str) -> list[str]:
    errors = []
    if len(data) < 52 or data[:4] != b"\x7fELF":
        return [f"{entry_name}: not a valid ELF binary (size={len(data)})"]

    ei_class = data[4]
    ei_data = data[5]
    endian = "<" if ei_data == 1 else ">"
    e_machine = struct.unpack_from(f"{endian}H", data, 18)[0]

    if abi in ("arm64-v8a", "x86_64"):
        expected_machine = EM_AARCH64 if abi == "arm64-v8a" else EM_X86_64
        if ei_class != ELFCLASS64 or e_machine != expected_machine:
            errors.append(f"{entry_name}: expected ELF64 machine={expected_machine}, got class={ei_class} machine={e_machine}")
            return errors
        e_phoff = struct.unpack_from(f"{endian}Q", data, 32)[0]
        e_phentsize, e_phnum = struct.unpack_from(f"{endian}HH", data, 54)
        for i in range(e_phnum):
            off = e_phoff + i * e_phentsize
            if off + 56 > len(data):
                errors.append(f"{entry_name}: truncated program header {i}")
                break
            p_type = struct.unpack_from(f"{endian}I", data, off)[0]
            p_align = struct.unpack_from(f"{endian}Q", data, off + 48)[0]
            if p_type == PT_LOAD and p_align < MIN_64BIT_ALIGN:
                errors.append(f"{entry_name}: PT_LOAD[{i}] align 0x{p_align:x} < 0x{MIN_64BIT_ALIGN:x} (16 KB requirement)")
    elif abi in ("armeabi-v7a", "x86"):
        expected_machine = EM_ARM if abi == "armeabi-v7a" else EM_386
        if ei_class != ELFCLASS32 or e_machine != expected_machine:
            errors.append(f"{entry_name}: expected ELF32 machine={expected_machine}, got class={ei_class} machine={e_machine}")
    return errors

all_errors = []
total_so = 0

for archive_path in sys.argv[1:]:
    print(f"=== Inspecting: {archive_path} ===")
    if not zipfile.is_zipfile(archive_path):
        all_errors.append(f"{archive_path}: not a valid ZIP/APK/AAB archive")
        continue

    abis_found: dict[str, int] = {}
    with zipfile.ZipFile(archive_path, "r") as zf:
        for info in zf.infolist():
            name = info.filename
            if not name.endswith(".so"):
                continue
            parts = name.split("/")
            abi = None
            if len(parts) >= 3 and parts[0] == "lib":
                abi = parts[1]
            elif len(parts) >= 4 and parts[1] == "lib":
                abi = parts[2]
            if abi is None:
                continue
            abis_found[abi] = abis_found.get(abi, 0) + 1
            total_so += 1
            if abi not in ("arm64-v8a", "armeabi-v7a", "x86", "x86_64"):
                all_errors.append(f"{archive_path}:{name}: unexpected ABI '{abi}'")
                continue
            data = zf.read(info)
            for err in inspect_elf(data, f"{archive_path}:{name}", abi):
                all_errors.append(err)

    # Enforce strict single-ABI purity for split APKs
    if "app-arm64-v8a-" in archive_path and set(abis_found.keys()) != {"arm64-v8a"}:
        all_errors.append(f"{archive_path}: split APK must contain only arm64-v8a, found {sorted(abis_found.keys())}")
    if "app-armeabi-v7a-" in archive_path and set(abis_found.keys()) != {"armeabi-v7a"}:
        all_errors.append(f"{archive_path}: split APK must contain only armeabi-v7a, found {sorted(abis_found.keys())}")

    if not abis_found:
        print("  (no native .so libraries packaged in this archive — pure JVM/Kotlin bytecode)")
    else:
        for abi, count in sorted(abis_found.items()):
            print(f"  ABI {abi}: {count} .so file(s)")

if all_errors:
    print("\nABI VERIFICATION FAILED:", file=sys.stderr)
    for err in all_errors:
        print(f"  - {err}", file=sys.stderr)
    sys.exit(1)

print(f"\nABI VERIFICATION PASSED (checked {total_so} native library entries).")
PYEOF
