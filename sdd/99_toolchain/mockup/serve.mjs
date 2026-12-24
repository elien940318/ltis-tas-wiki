// 시안 미리보기 서버 (101, R-101): out/ 의 HTML만 127.0.0.1:<포트>(기본 5180)에 내려 준다
import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
const root = path.join(path.dirname(new URL(import.meta.url).pathname.replace(/^\/([A-Z]:)/, '$1')), 'out');
const port = Number(process.env.PORT) || 5180;
http
  .createServer((req, res) => {
    const name = path.basename(decodeURIComponent(req.url.split('?')[0])) || 'index.html';
    const file = path.join(root, name);
    if (!name.endsWith('.html') || !fs.existsSync(file)) {
      res.writeHead(404);
      return res.end('없음');
    }
    res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
    fs.createReadStream(file).pipe(res);
  })
  .listen(port, '127.0.0.1', () => console.log('시안 서버 http://127.0.0.1:' + port + '/'));
