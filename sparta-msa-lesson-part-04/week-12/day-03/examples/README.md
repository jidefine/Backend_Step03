# TCP 로 로그 전송 테스트

Logstash 의 TCP input(5001)은 **JSON 한 줄 = 이벤트 하나**로 읽습니다. (`codec => json_lines`)

```shell
cd week-12/day-03/examples
cat 1.json
# {"message":"cmu_test","level":"INFO","service":"order-api"}

# nc (Netcat): 네트워크로 데이터를 읽고 쓰는 명령어. 파일 내용을 5001 포트로 전송
nc -w 1 localhost 5001 < 1.json
echo '{"message":"hello world","level":"WARN","service":"product-api"}' | nc -w 1 localhost 5001

# Windows PowerShell
$tcpClient = New-Object System.Net.Sockets.TcpClient("localhost", 5001); $stream = $tcpClient.GetStream(); $writer = New-Object System.IO.StreamWriter($stream); $writer.WriteLine('{"message":"hello world","level":"WARN","service":"product-api"}'); $writer.Flush(); $tcpClient.Close()

# 저장 확인
curl "http://localhost:9200/applog-tcp-*/_search?pretty"
```

- macOS / Linux 에는 `nc` 가 기본으로 있습니다. Windows 는 위 PowerShell 명령을 사용합니다.
- `-w 1` : 전송 후 1초 기다렸다가 연결을 닫습니다.
