S=/tmp/claude-0/s/897111858058/scratchpad; cd $S/m3/kt; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
M=/home/user/Pulse/.claude/worktrees/agent-a469ee5f82e708b10/app/src/main/java/com/umutk/pulse/extras/maps
CP=$(ls *.jar | tr '\n' ':'); LCP=$(ls json-20240303.jar lib/*.jar lib/j/*.jar kotlin-stdlib-2.0.21.jar | grep -v plugin | tr '\n' ':')
F=$(ls $M/Street*.kt $M/CityTiles.kt $M/Overpass.kt $M/MapSky.kt)
timeout 170 java -Xmx3g -XX:TieredStopAtLevel=1 -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -nowarn -jvm-target 17 -Xskip-metadata-version-check -Xplugin=lib/plugin.jar -cp "$LCP" -d $S/ga/out $F $S/ga/stub 2>&1 | grep -v "^warning" | grep -v "^	at" | grep -A1 "error" | cut -c1-330 | head -40
