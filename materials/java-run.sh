#!/usr/bin/env bash
set -euo pipefail

export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
export PATH="$JAVA_HOME/bin:$PATH"
export LANG=en_US.UTF-8 LC_ALL=en_US.UTF-8

fixture="${2:-$PWD/.workshop/ReceiptTest.java}"
config="${3:-workshop/sleep-check/config/sleep-check.xml}"

if [[ "${1:-}" == "warm" ]]; then
  pom=.workshop/tooling/pom.xml
else
  pom=workshop/sleep-check/pom.xml
fi

case "${1:-}" in
  warm|test)
    ./mvnw -B --no-transfer-progress -f "$pom" test dependency:build-classpath \
      -DincludeScope=runtime -Dmdep.outputFile="$PWD/.workshop/checkstyle.cp"
    ;;
  ast)
    java -cp "$(cat .workshop/checkstyle.cp)" com.puppycrawl.tools.checkstyle.Main -t "$fixture"
    ;;
  audit|attach)
    debug_args=()
    if [[ "$1" == "attach" ]]; then
      debug_args=(-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5007)
    fi
    classpath="workshop/sleep-check/target/classes:$(cat .workshop/checkstyle.cp)"
    cmd=(java -cp "$classpath" com.puppycrawl.tools.checkstyle.Main
      -c "$config" "$fixture")
    if [[ "$1" == "attach" ]]; then
      exec java "${debug_args[@]}" "${cmd[@]:1}"
    else
      exec "${cmd[@]}"
    fi
    ;;
  *)
    printf 'Usage: %s warm|test|ast|audit|attach [fixture.java] [policy.xml]\n' "$0" >&2
    exit 2
    ;;
esac
