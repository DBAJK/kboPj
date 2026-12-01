import os
import subprocess
import sys

from apscheduler.schedulers.blocking import BlockingScheduler

# 이 파일과 같은 폴더의 수집 스크립트를 현재 Python 으로 실행한다 (절대경로 · PC 별 경로 의존 제거)
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
SCRIPTS = ["playerRecord.py", "scoreBoard.py"]


def run_scripts():
    for script in SCRIPTS:
        subprocess.run([sys.executable, os.path.join(SCRIPT_DIR, script)], cwd=SCRIPT_DIR)


scheduler = BlockingScheduler()

# cron 표현식 기반
scheduler.add_job(run_scripts, 'cron', hour=18, minute=0)    # 오후 6시
scheduler.add_job(run_scripts, 'cron', hour=23, minute=50)   # 오후 11시 50분

print("스케줄러 시작됨...")
scheduler.start()
