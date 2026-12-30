# Makes the installer, the portable copy and their checksums out of target/release/Meowtify.exe.
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$version = (Select-String '^version = "([^"]+)"' "$root/Cargo.toml").Matches[0].Groups[1].Value
$out = New-Item -ItemType Directory -Force -Path "$root/dist/windows"
$portable = Join-Path $out "Meowtify-$version-Portable.exe"
$setup = Join-Path $out "Meowtify-$version-Setup.exe"
# Keep the previous filename alongside Meowtify so older Stopify installs can upgrade in-app.
$legacyPortable = Join-Path $out "Stopify-$version-Portable.exe"
Copy-Item "$root/target/release/Meowtify.exe" $portable -Force
Copy-Item $portable $legacyPortable -Force
Copy-Item $portable $setup -Force
# The app opens as its own installer when it ends with this. See crates/meowtify/src/setup/install.rs.
[IO.File]::AppendAllText($setup, 'Meowtify.Setup.v1', [Text.Encoding]::ASCII)
$sums = Get-Item $setup, $portable, $legacyPortable | ForEach-Object {
    "$((Get-FileHash $_ -Algorithm SHA256).Hash.ToLower())  $($_.Name)"
}
[IO.File]::WriteAllText((Join-Path $out 'SHA256SUMS.txt'), ($sums -join "`n") + "`n")
Get-ChildItem $out
