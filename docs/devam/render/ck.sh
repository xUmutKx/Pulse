S=/tmp/claude-0/s/897111858058/scratchpad; cd $S/m3/kt; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
M=/home/user/Pulse/.claude/worktrees/agent-a3ba54bf99c51650e/app/src/main/java/com/umutk/pulse/extras/maps; mkdir -p $S/sg3/src $S/sg3/out; for f in StreetShapes StreetWorld StreetShader StreetProps StreetRooms StreetLife CityTiles Overpass StreetSky StreetPlanes; do [ -f $M/$f.kt ] && cp $M/$f.kt $S/sg3/src/; done
CP=$(ls *.jar | tr '\n' ':')
# org.json must come before android.jar, whose classes only throw
timeout 110 java -Xmx3g -XX:TieredStopAtLevel=1 -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -nowarn -jvm-target 17 -cp "json-20240303.jar:kotlin-stdlib-2.0.21.jar" -d $S/sg3/out $S/sg3/src 2>&1 | grep -v "^warning" | grep -v "^	at" | cut -c1-240 | head -40
