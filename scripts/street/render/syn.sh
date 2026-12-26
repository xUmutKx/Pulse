# syntax only: names nobody knows here are no matter
S=/tmp/claude-0/-home-user-Pulse/2ae7cffc-bdb0-54fb-91e9-a8e13a0bb9ce/scratchpad; CP=$(ls $S/kc/*.jar | tr '\n' ':'); rm -rf $S/synout
timeout 110 java -Xmx2g -XX:TieredStopAtLevel=1 -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-reflect -nowarn -jvm-target 17 -cp "$S/kc/kotlin-stdlib-2.0.21.jar" -no-stdlib -d $S/synout "$@" 2>&1 | grep -iE "syntax|expecting|unexpected|conflicting decl|redeclar" | cut -c1-260 | head -20
