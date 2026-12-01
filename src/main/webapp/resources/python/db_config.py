"""수집 스크립트 공통 DB 접속 설정.

읽는 순서 : 환경변수 → db.properties
db.properties 는 Spring 과 같은 파일을 쓴다.
  - 소스에서 실행할 때 : src/main/resources/db.properties
  - WAR 배포 후 실행할 때 : WEB-INF/classes/db.properties
"""
import os

_HERE = os.path.dirname(os.path.abspath(__file__))
_PROPERTY_CANDIDATES = [
    os.path.join(_HERE, '..', '..', '..', 'resources', 'db.properties'),   # src/main/webapp/resources/python → src/main/resources
    os.path.join(_HERE, '..', '..', 'WEB-INF', 'classes', 'db.properties'),  # <webapp>/resources/python → <webapp>/WEB-INF/classes
]

_DEFAULTS = {
    'KBO_DB_HOST': 'localhost',
    'KBO_DB_PORT': '3306',
    'KBO_DB_NAME': 'kboPj',
    'KBO_DB_USER': 'root',
}


def _read_properties():
    for path in _PROPERTY_CANDIDATES:
        if os.path.isfile(path):
            props = {}
            with open(path, encoding='utf-8') as f:
                for line in f:
                    line = line.strip()
                    if not line or line.startswith('#') or '=' not in line:
                        continue
                    key, value = line.split('=', 1)
                    props[key.strip()] = value.strip()
            return props
    return {}


def _get(key, props):
    value = os.environ.get(key) or props.get(key) or _DEFAULTS.get(key)
    if not value:
        raise RuntimeError(f'{key} 가 설정되지 않았습니다. 환경변수나 db.properties 에 지정하세요.')
    return value


def get_db_config():
    """pymysql · mysql.connector 공통으로 쓰는 접속 정보."""
    props = _read_properties()
    return {
        'host': _get('KBO_DB_HOST', props),
        'port': int(_get('KBO_DB_PORT', props)),
        'database': _get('KBO_DB_NAME', props),
        'user': _get('KBO_DB_USER', props),
        'password': _get('KBO_DB_PASSWORD', props),
    }
