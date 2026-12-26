#!/bin/bash
# Start the Worker Committee app (backend + frontend) reliably.

cd "$(dirname "$0")" || exit 1

BOLD=$(tput bold)
RED=$(tput setaf 1)
GREEN=$(tput setaf 2)
CYA=$(tput setaf 6)
RST=$(tput sgr0)

echo "${BOLD}${CYA}== Worker Committee App ==${RST}"

# 1. Kill any stale node/java processes (so ports 5173/8080 are free)
echo "${CYA}[1/5]${RST} Cleaning up previous processes..."
powershell.exe -Command "Get-Process node,java -ErrorAction SilentlyContinue | Stop-Process -Force"
sleep 3

# 2. Build backend jar from the current sources
JAR="committee-backend/target/committee-backend-0.0.1-SNAPSHOT.jar"
echo "${CYA}[2/5]${RST} Checking backend build..."
echo "  Building backend jar..."
(cd committee-backend && ./mvnw -q package -DskipTests) || { echo "${RED}Backend build failed${RST}"; exit 1; }

# 3. Start backend on port 8080
echo "${CYA}[3/5]${RST} Starting backend on :8080..."
powershell.exe -Command "Start-Process java -ArgumentList '-jar','committee-backend/target/committee-backend-0.0.1-SNAPSHOT.jar' -WorkingDirectory 'C:\\Users\\admin\\OneDrive\\Desktop\\worker-committee-app\\committee-backend' -WindowStyle Hidden"

# Wait for backend to be ready (login endpoint responds)
echo "  Waiting for backend..."
for i in $(seq 1 30); do
  CODE=$(curl -s -o /dev/null -w "%{http_code}" -X POST http://localhost:8080/api/members/login \
        -H "Content-Type: application/json" -d '{"employeeId":"x","password":"x"}' 2>/dev/null)
  if [ "$CODE" = "400" ] || [ "$CODE" = "200" ]; then
    echo "  ${GREEN}Backend ready (port 8080)${RST}"
    break
  fi
  if ! kill -0 $$ 2>/dev/null; then exit 1; fi
  sleep 2
done

# 4. Start frontend (Vite) on 5173 with proxy to backend
echo "${CYA}[4/5]${RST} Starting frontend on :5173 (proxied to :8080)..."
powershell.exe -Command "Start-Process npm -ArgumentList 'run','dev' -WorkingDirectory 'C:\\Users\\admin\\OneDrive\\Desktop\\worker-committee-app\\frontend' -WindowStyle Hidden"

echo "  Waiting for frontend..."
for i in $(seq 1 30); do
  CODE=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:5173 2>/dev/null)
  if [ "$CODE" = "200" ]; then
    echo "  ${GREEN}Frontend ready (port 5173)${RST}"
    break
  fi
  sleep 2
done

# 5. Open in Edge
echo "${CYA}[5/5]${RST} Opening in Edge..."
powershell.exe -Command "Start-Process msedge 'http://localhost:5173'"

echo ""
echo "${BOLD}${GREEN}Done! App is at http://localhost:5173${RST}"
echo "  Backend : http://localhost:8080"
echo "  (Ctrl+C to stop watching; the app keeps running)"