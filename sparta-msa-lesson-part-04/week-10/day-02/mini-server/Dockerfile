# 1. 기본 이미지 선택 (slim: 빌드 도구 등을 뺀 경량 공식 이미지)
FROM python:3.12-slim

# 2. 작업 디렉토리 설정
WORKDIR /app

# 3. 필요 패키지 목록 복사 (소스보다 먼저 복사해 레이어 캐시 활용)
COPY requirements.txt .

# 4. 패키지 설치 (--no-cache-dir: pip 다운로드 캐시를 이미지에 남기지 않음)
RUN pip install --no-cache-dir -r requirements.txt

# 5. 소스 코드 복사
COPY . .

# 6. 문서화: 이 컨테이너는 5000 포트를 사용한다
EXPOSE 5000

# 7. 컨테이너 시작 시 실행할 명령어 지정
CMD ["python", "app.py"]
