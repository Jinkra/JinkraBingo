# 编译 SLATT 版 BingoReloaded，成品在 dist。
# 用法：.\build.ps1            依赖默认取本地 Bingo 服（..\slatt\servers\bingo），JDK 默认取 ..\openjdk-26
param([string]$Server = "$PSScriptRoot\..\slatt\servers\bingo", [string]$Jdk = "$PSScriptRoot\..\openjdk-26")
$ErrorActionPreference = 'Stop'
if (-not (Test-Path "$Jdk\bin\javac.exe")) { throw '找不到 JDK，请用 -Jdk 指定 JDK 21 以上的文件夹' }
$paper = @(Get-ChildItem "$Server\versions" -Recurse -Filter 'paper-*.jar') | Select-Object -First 1
if (-not $paper) { throw '找不到 versions\...\paper-*.jar，请用 -Server 指定启动过一次的 Paper 1.21.4 服务端' }
$need = foreach ($n in 'packetevents-spigot-*.jar', 'PlaceholderAPI-*.jar') { $f = Get-ChildItem "$Server\plugins" -Filter $n | Select-Object -First 1; if (-not $f) { throw "plugins 里缺少 $n" }; $f.FullName }
# 插件要排在服务端的库后面：packetevents 自带旧版 adventure
$cp = @("$PSScriptRoot\libs\bundled.jar", "$PSScriptRoot\libs\annotations-20.1.0.jar", $paper.FullName) + @(Get-ChildItem "$Server\libraries" -Recurse -Filter *.jar | ForEach-Object FullName) + $need
$version = ([regex]'(?m)^version:\s*(\S+)').Match([IO.File]::ReadAllText("$PSScriptRoot\src\main\resources\plugin.yml")).Groups[1].Value
$tmp = "$PSScriptRoot\.build"; if (Test-Path $tmp) { Remove-Item $tmp -Recurse -Force }
[void](New-Item -ItemType Directory "$tmp\out", "$PSScriptRoot\dist" -Force)
try {
    # 写进参数文件，免得命令行太长；里面的反斜杠要写成斜杠
    $java = Get-ChildItem "$PSScriptRoot\src\main\java" -Recurse -Filter *.java | ForEach-Object { "`"$($_.FullName)`"" }
    $line = "--release 21 -g -proc:none -nowarn -encoding UTF-8 -cp `"$($cp -join ';')`" -d `"$tmp\out`" $java" -replace '\\', '/'
    [IO.File]::WriteAllText("$tmp\args.txt", $line, (New-Object Text.UTF8Encoding $false))
    & "$Jdk\bin\javac.exe" "@$tmp\args.txt"; if ($LASTEXITCODE) { throw '编译失败' }
    Copy-Item "$PSScriptRoot\src\main\resources\*" "$tmp\out" -Recurse
    # bundled.jar 里是打包进来的第三方库和原来的清单文件，清单里的 mojang 映射标记不能丢
    $jar = "$tmp\out.jar"; Copy-Item "$PSScriptRoot\libs\bundled.jar" $jar
    & "$Jdk\bin\jar.exe" --update --file $jar -C "$tmp\out" .; if ($LASTEXITCODE) { throw '打包失败' }
    Move-Item $jar "$PSScriptRoot\dist\BingoReloaded-$version-all.jar" -Force
} finally { Remove-Item $tmp -Recurse -Force }
"已生成 dist\BingoReloaded-$version-all.jar"
