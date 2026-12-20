#!/usr/bin/env bash
#
# HAI704I Lab 5 - replays steps 0 to 3 against the four real services and records the
# traces that the report includes.
#
# Prerequisite: `mvn clean package` already run in the folder that holds the four modules.
# Usage, from that folder:   ./scripts/run-tests.sh [trace-folder]
# Default trace folder:      ../traces  (next to the source folder)
# Needs: bash, java 17+, curl, awk, sed, tr, cut. On Windows use Git Bash or WSL.
# The script starts and stops the four services itself: nothing may listen on 8080-8083.

set -u

cd "$(dirname "$0")/.." || exit 1
ROOT=$(pwd)
TRACES=${1:-"$ROOT/../traces"}
mkdir -p "$TRACES" || exit 1
TRACES=$(cd "$TRACES" && pwd)
LOGS=$(mktemp -d 2>/dev/null || mktemp -d -t lab5)

EMPLOYEE_JAR=employee/target/employe-rest.jar
PAYROLL_JAR=payroll/target/payroll.jar
EQUIPMENT_JAR=equipment/target/equipment.jar
ONBOARDING_JAR=onboarding/target/onboarding.jar

for jar in "$EMPLOYEE_JAR" "$PAYROLL_JAR" "$EQUIPMENT_JAR" "$ONBOARDING_JAR"; do
  [ -f "$jar" ] || { echo "Missing $jar: run 'mvn clean package' in $ROOT first."; exit 1; }
done
for port in 8080 8081 8082 8083; do
  if curl -s -o /dev/null --max-time 1 "http://localhost:$port/"; then
    echo "Port $port is already in use: stop the running services first."; exit 1
  fi
done

# ---------------------------------------------------------------- process handling

PID_EMPLOYEE=""; PID_PAYROLL=""; PID_EQUIPMENT=""; PID_ONBOARDING=""
LAUNCHED=""

launch() {                       # launch <name> <jar> [options...]  -> pid in $LAUNCHED
  local name=$1 jar=$2
  shift 2
  java -jar "$jar" "$@" >"$LOGS/$name.log" 2>&1 &
  LAUNCHED=$!
}

stop_pid() {
  local pid=$1 n=0
  [ -z "$pid" ] && return 0
  kill "$pid" 2>/dev/null || return 0
  while kill -0 "$pid" 2>/dev/null && [ $n -lt 20 ]; do sleep 0.5; n=$((n + 1)); done
  kill -9 "$pid" 2>/dev/null
  wait "$pid" 2>/dev/null
  return 0
}

stop_all() {
  stop_pid "$PID_ONBOARDING"; stop_pid "$PID_EQUIPMENT"
  stop_pid "$PID_PAYROLL";    stop_pid "$PID_EMPLOYEE"
  PID_EMPLOYEE=""; PID_PAYROLL=""; PID_EQUIPMENT=""; PID_ONBOARDING=""
}

cleanup() { stop_all; rm -rf donnees; }
trap cleanup EXIT
trap 'exit 130' INT TERM

wait_up() {                      # wait_up <name> <port>: any HTTP answer means the process listens
  local name=$1 port=$2 i=0
  while [ $i -lt 120 ]; do
    curl -s -o /dev/null --max-time 2 "http://localhost:$port/" && return 0
    sleep 1; i=$((i + 1))
  done
  echo "$name did not answer on port $port within 120 s. Last log lines:"
  tail -n 15 "$LOGS/$name.log"
  exit 1
}

# Restart everything from a clean state (what the README calls "reset").
# Options for each service come from EMPLOYEE_OPTS, PAYROLL_OPTS, EQUIPMENT_OPTS, ONBOARDING_OPTS.
fresh() {
  stop_all
  rm -rf donnees
  # shellcheck disable=SC2086
  launch employee   "$EMPLOYEE_JAR"   ${EMPLOYEE_OPTS:-};   PID_EMPLOYEE=$LAUNCHED
  # shellcheck disable=SC2086
  launch payroll    "$PAYROLL_JAR"    ${PAYROLL_OPTS:-};    PID_PAYROLL=$LAUNCHED
  # shellcheck disable=SC2086
  launch equipment  "$EQUIPMENT_JAR"  ${EQUIPMENT_OPTS:-};  PID_EQUIPMENT=$LAUNCHED
  # shellcheck disable=SC2086
  launch onboarding "$ONBOARDING_JAR" ${ONBOARDING_OPTS:-}; PID_ONBOARDING=$LAUNCHED
  wait_up employee 8080; wait_up payroll 8081; wait_up equipment 8082; wait_up onboarding 8083
}

# ---------------------------------------------------------------- trace helpers

T=""
begin() { T="$TRACES/$1.txt"; : > "$T"; }
say()   { printf '%s\n' "$*" >> "$T"; }

# run '<command>': writes "$ command" then its output (CR removed, long lines cut at 170
# characters) in the trace, followed by one blank line
run() {
  local out
  out=$(eval "$1" 2>&1 | grep -v '^Picked up' | tr -d '\r' | cut -c1-170)
  printf '$ %s\n%s\n\n' "$1" "$out" >> "$T"
}

LOGMARK=0
mark() { LOGMARK=$(wc -l < "$LOGS/onboarding.log"); }

# Spring Boot log record -> "LEVEL Class: message" (only the orchestrator's own loggers)
clean_log() {
  awk '
    /^[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]T/ {
      i = index($0, " --- "); if (!i) next
      rest = substr($0, i + 5)
      if (!match(rest, /[ ]+:[ ]/)) next
      head = substr(rest, 1, RSTART - 1); msg = substr(rest, RSTART + RLENGTH)
      n = split(head, parts, " "); logger = parts[n]; sub(/.*\./, "", logger)
      if (logger != "OnboardingService" && logger != "Retry") next
      printf "%-5s %s: %s\n", $2, logger, msg
    }'
}
show_log() {
  say "# Journal de l'orchestrateur (service onboarding) : les lignes écrites par cette requête"
  tail -n +$((LOGMARK + 1)) "$LOGS/onboarding.log" | clean_log | cut -c1-170 >> "$T"
  printf '\n' >> "$T"
}

# post_onboarding: the request of the lab, recorded in the trace; sets STATUS, BODY, ELAPSED
post_onboarding() {
  local cmd='curl -s -i -X POST http://localhost:8083/api/v1/onboardings -H "Content-Type: application/json" -d @requests/employee.json -w "\n[total time %{time_total} s]\n"'
  local out
  mark
  out=$(eval "$cmd" 2>&1 | tr -d '\r')
  printf '$ %s\n%s\n\n' "$cmd" "$out" | cut -c1-170 >> "$T"
  STATUS=$(printf '%s\n' "$out" | head -1 | awk '{print $2}')
  BODY=$(printf '%s\n' "$out" | grep -E '^\{' | head -1)
  ELAPSED=$(printf '%s\n' "$out" | sed -n 's/.*\[total time \([0-9.]*\) s\].*/\1/p')
  show_log
}

# state: what is left in each service. Sets EMP (HTTP status), PAY and EQ ("empty" or "present")
state() {
  say "# Que reste-t-il dans les trois services ?"
  run 'curl -s -o /dev/null -w "employee E-2001 : HTTP %{http_code}\n" http://localhost:8080/api/v1/employes/E-2001'
  run 'curl -s http://localhost:8081/api/v1/payroll-accounts'
  if curl -s -o /dev/null --max-time 2 http://localhost:8082/; then
    run 'curl -s http://localhost:8082/api/v1/assignments'
  fi
  EMP=$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/api/v1/employes/E-2001)
  PAY=$(curl -s http://localhost:8081/api/v1/payroll-accounts)
  EQ=$(curl -s --max-time 2 http://localhost:8082/api/v1/assignments)
  [ "$PAY" = "[]" ] && PAY=empty || PAY=present
  if [ "$EQ" = "[]" ]; then EQ=empty; elif [ -z "$EQ" ]; then EQ=unreachable; else EQ=present; fi
}

PASS=0; FAIL=0
expect() {                       # expect <what> <actual> <expected>
  if [ "$2" = "$3" ]; then
    printf '  ok    %s: %s\n' "$1" "$2"; say "# contrôle ok : $1 = $2"; PASS=$((PASS + 1))
  else
    printf '  FAIL  %s: got %s, expected %s\n' "$1" "$2" "$3"; say "# CONTRÔLE ÉCHOUÉ : $1 = $2 (attendu $3)"; FAIL=$((FAIL + 1))
  fi
}
under() {                        # under <quoi> <secondes> <limite>
  if awk -v t="$2" -v l="$3" 'BEGIN { exit !(t < l) }'; then expect "$1 sous $3 s" ok ok
  else expect "$1 sous $3 s" "${2}s" "moins de ${3}s"; fi
}
atleast() {                      # atleast <what> <seconds> <limit>
  if awk -v t="$2" -v l="$3" 'BEGIN { exit !(t >= l) }'; then expect "$1 au moins $3 s" ok ok
  else expect "$1 au moins $3 s" "${2}s" "${3}s ou plus"; fi
}
heading() { printf '\n== %s\n' "$1"; }

# ---------------------------------------------------------------- scenarios

heading "Step 0 and Step 1: normal run"
fresh
begin step0
say "# Étape 0 - quatre processus à l'écoute sur quatre ports (toute réponse HTTP prouve qu'un processus écoute)"
command -v jps >/dev/null 2>&1 && run 'jps -l | grep -E "employe-rest|payroll|equipment|onboarding"'
run 'for p in 8080 8081 8082 8083; do curl -s -o /dev/null -w "port $p: HTTP %{http_code}\n" http://localhost:$p/; done'
run 'curl -s -i http://localhost:8080/api/v1/employes'
run 'curl -s -i http://localhost:8081/api/v1/payroll-accounts'
run 'curl -s -i http://localhost:8082/api/v1/assignments'
expect "GET collection employee" "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/api/v1/employes)" 200
expect "GET collection payroll"  "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8081/api/v1/payroll-accounts)" 200
expect "GET collection equipment" "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8082/api/v1/assignments)" 200

begin step1
say "# Étape 1 - onboarding de E-2001 avec les quatre services démarrés"
post_onboarding
state
expect "POST /onboardings" "$STATUS" 201
case "$BODY" in *COMPLETED*LAPTOP-*) expect "résultat" COMPLETED COMPLETED ;; *) expect "résultat" "$BODY" COMPLETED ;; esac
expect "employé présent" "$EMP" 200
expect "compte de paie présent" "$PAY" present
expect "ordinateur affecté" "$EQ" present

heading "Step 2: observe the problem (compensation switched off, no stock)"
EQUIPMENT_OPTS="--equipment.stock=0" ONBOARDING_OPTS="--onboarding.compensation=false" fresh
begin step2a
say "# Étape 2 - ce que laisse la chaîne naïve : pas de compensation, equipment n'a plus d'ordinateur"
post_onboarding
state
expect "POST /onboardings (sans compensation)" "$STATUS" 409
expect "employé laissé en place" "$EMP" 200
expect "compte de paie laissé en place" "$PAY" present

heading "Step 2: Saga with compensation (no stock)"
EQUIPMENT_OPTS="--equipment.stock=0" fresh
begin step2b
say "# Point de contrôle 2 - même requête avec la Saga : sans stock, 409 et rien ne subsiste"
post_onboarding
state
expect "POST /onboardings (sans stock)" "$STATUS" 409
expect "employé supprimé" "$EMP" 404
expect "compte de paie supprimé" "$PAY" empty
expect "aucun ordinateur affecté" "$EQ" empty

heading "Step 3: transient failure of payroll (fail-first=2)"
PAYROLL_OPTS="--payroll.fail-first=2" fresh
begin step3a
say "# Test 1 - panne transitoire : payroll répond 503 deux fois, puis fonctionne"
post_onboarding
state
expect "POST /onboardings" "$STATUS" 201
atleast "durée (pauses 500 ms + 1000 ms)" "$ELAPSED" 1.5
expect "compte de paie présent" "$PAY" present

heading "Step 3: long failure of payroll (fail-first=99)"
PAYROLL_OPTS="--payroll.fail-first=99" fresh
begin step3b
say "# Test 2 - panne longue : payroll ne revient pas, 3 tentatives puis compensation"
post_onboarding
state
expect "POST /onboardings" "$STATUS" 503
expect "employé supprimé" "$EMP" 404
expect "compte de paie supprimé" "$PAY" empty
expect "aucun ordinateur affecté" "$EQ" empty

heading "Step 3: equipment down"
fresh
stop_pid "$PID_EQUIPMENT"; PID_EQUIPMENT=""
begin step3c
say "# Test 3 - equipment arrêté : l'employé et le compte de paie sont conservés"
post_onboarding
state
expect "POST /onboardings" "$STATUS" 202
case "$BODY" in *EQUIPMENT_PENDING*) expect "résultat" EQUIPMENT_PENDING EQUIPMENT_PENDING ;; *) expect "résultat" "$BODY" EQUIPMENT_PENDING ;; esac
expect "employé conservé" "$EMP" 200
expect "compte de paie conservé" "$PAY" present

heading "Step 3: slow equipment (6 s delay, 2 s timeout)"
EQUIPMENT_OPTS="--equipment.delay-ms=6000" fresh
begin step3d
say "# Test 4 - equipment répond après 6 s mais l'orchestrateur abandonne après 2 s"
post_onboarding
expect "POST /onboardings" "$STATUS" 202
under "temps de réponse" "$ELAPSED" 5
say "# Le client a reçu 202 tout de suite, mais equipment continue de travailler. On attend 6 s puis on regarde ses données :"
sleep 6
state
expect "ordinateur affecté malgré le 202" "$EQ" present
say "# Rejouer la requête vers equipment est sans danger : même employé, même ordinateur (200, pas de second ordinateur)"
run 'curl -s -i -X POST http://localhost:8082/api/v1/assignments -H "Content-Type: application/json" -d "{\"employeeId\":\"E-2001\"}"'
REPLAY=$(curl -s -o /dev/null -w '%{http_code}' -X POST http://localhost:8082/api/v1/assignments -H "Content-Type: application/json" -d '{"employeeId":"E-2001"}')
expect "affectation rejouée" "$REPLAY" 200
run 'curl -s http://localhost:8082/api/v1/assignments'

# ---------------------------------------------------------------- summary
printf '\n%s checks passed, %s failed. Traces written in %s\n' "$PASS" "$FAIL" "$TRACES"
[ "$FAIL" -eq 0 ]
