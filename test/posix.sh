#!/bin/bash
# Usage: posix.sh <jbx binary with jbx.jar beside it>. Uses its own JBANG_DIR.
jbx=$(cd "$(dirname "$1")" && pwd)/$(basename "$1")
echo_java=$(cd "$(dirname "$0")" && pwd)/Echo.java
export JBANG_DIR=$(mktemp -d)
failed=0
# a runner has Java 21 only: jr asks before it fetches Java 25, and there is nobody to ask
"$jbx" -Xjr:yes version || { echo "FAIL first run"; exit 1; }
check() { if [ "$2" = "$3" ]; then echo "PASS $1"; else echo "FAIL $1"; echo "  want: $2"; echo "  got:  $3"; failed=1; fi; }
check "arguments" "$(printf '[%s]\n' 'a b' 'c&d' '$HOME' "it's" 'say "hi"' '*' 'a>b' 'back\slash' 'αβγδ')" \
    "$("$jbx" "$echo_java" 'a b' 'c&d' '$HOME' "it's" 'say "hi"' '*' 'a>b' 'back\slash' 'αβγδ')"
"$jbx" "$echo_java" --exit 7; check "exit code" 7 $?
check "piped input" "stdin=piped text" "$(echo 'piped text' | "$jbx" "$echo_java" --stdin)"
check "code option" 42 "$("$jbx" -c 'System.out.println(6*7)')"
check "dependency" 5 "$("$jbx" --deps com.google.code.gson:gson:2.13.2 -c 'System.out.println(new com.google.gson.Gson().toJson(5))')"
"$jbx" install; check "install" 0 $?
exit $failed
