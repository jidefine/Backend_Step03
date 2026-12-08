import os
import socket

from flask import Flask

app = Flask(__name__)


@app.route('/')
def hello():
    return 'Hello, Docker! This is a Python Flask application.'


@app.route('/health')
def health():
    # hostname 은 컨테이너 ID 앞 12자리와 같다. 어떤 컨테이너가 응답했는지 확인할 수 있다
    return {'status': 'healthy', 'hostname': socket.gethostname()}


if __name__ == '__main__':
    # 컨테이너 밖에서 접속할 수 있도록 0.0.0.0 으로 바인딩
    debug = os.getenv('FLASK_DEBUG', 'false').lower() == 'true'
    app.run(host='0.0.0.0', port=5000, debug=debug)
