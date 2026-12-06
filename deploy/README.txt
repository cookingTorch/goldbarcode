# OCI 배포 가이드 (Ubuntu 22.04/24.04 기준, 미검증 초안 - 처음 한 번은 직접 확인하며 진행할 것)

1. 인스턴스: 서울 리전. Always Free 의 AMD VM.Standard.E2.1.Micro 도 이 서버에는 충분하다.
2. OCI 보안 목록(Security List)에서 인바운드는 TCP 80, 443 만 연다. 8080 은 열지 않는다(서버는 127.0.0.1 에만 바인딩).
   Ubuntu OCI 이미지는 iptables 가 기본으로 막고 있으므로 80/443 허용 규칙도 필요하다.
3. 도메인의 A 레코드를 서버 공인 IP로 지정한다.
4. 서버 설치:
   sudo apt update && sudo apt install -y python3-venv sqlite3 caddy
   sudo useradd -r -m -d /opt/goldbarcode goldbarcode
   # 이 프로젝트의 server/, deploy/ 폴더를 /opt/goldbarcode 로 복사 (scp 등)
   sudo -u goldbarcode python3 -m venv /opt/goldbarcode/.venv
   sudo -u goldbarcode /opt/goldbarcode/.venv/bin/pip install -r /opt/goldbarcode/server/requirements.txt
   sudo mkdir -p /var/lib/goldbarcode && sudo chown goldbarcode: /var/lib/goldbarcode
   sudo cp /opt/goldbarcode/deploy/goldbarcode.service /etc/systemd/system/
   sudo systemctl daemon-reload && sudo systemctl enable --now goldbarcode
5. 관리자 초기 비밀번호는 최초 기동 로그에 한 번만 출력된다: sudo journalctl -u goldbarcode | grep -A3 "관리자 계정"
6. HTTPS: Caddyfile 의 도메인을 바꿔 /etc/caddy/Caddyfile 로 복사 후 sudo systemctl reload caddy
7. 백업: chmod +x deploy/backup.sh 후 root crontab 에 등록. 복구는 서버를 멈추고 백업 파일을 DB 경로로 복사.
8. 클라이언트 로그인 화면의 서버 주소에 https://gold.example.com 입력.
