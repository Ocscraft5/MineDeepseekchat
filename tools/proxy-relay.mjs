// Local CONNECT proxy that fixes DNS poisoning for maven.neoforged.net.
// Java cannot pin an IP, so we tunnel CONNECT to the known CDN77 address through
// the Hiddify proxy instead of letting it resolve the poisoned name.
import net from 'node:net';

const LISTEN = 18080;
const UPSTREAM = { host: '127.0.0.1', port: 26561 };
const PINNED = new Map([
  ['maven.neoforged.net', '195.181.172.6'],
]);

const server = net.createServer((client) => {
  let buffer = Buffer.alloc(0);
  const onData = (chunk) => {
    buffer = Buffer.concat([buffer, chunk]);
    const end = buffer.indexOf('\r\n\r\n');
    if (end === -1) {
      if (buffer.length > 8192) client.destroy();
      return;
    }
    client.removeListener('data', onData);
    const head = buffer.subarray(0, end).toString('latin1');
    const rest = buffer.subarray(end + 4);
    const first = head.split('\r\n')[0] || '';
    const [method, target] = first.split(' ');
    if (method !== 'CONNECT' || !target) {
      client.end('HTTP/1.1 405 Method Not Allowed\r\n\r\n');
      return;
    }
    const [host, portText] = target.split(':');
    const port = Number(portText || 443);
    const pinned = PINNED.get(host);
    const connectTarget = pinned ? pinned + ':' + port : host + ':' + port;

    const upstream = net.connect(UPSTREAM.port, UPSTREAM.host, () => {
      upstream.write('CONNECT ' + connectTarget + ' HTTP/1.1\r\nHost: ' + connectTarget + '\r\n\r\n');
    });
    let upBuffer = Buffer.alloc(0);
    const onUpData = (chunk) => {
      upBuffer = Buffer.concat([upBuffer, chunk]);
      const sep = upBuffer.indexOf('\r\n\r\n');
      if (sep === -1) return;
      upstream.removeListener('data', onUpData);
      const statusLine = upBuffer.subarray(0, upBuffer.indexOf('\r\n')).toString('latin1');
      const leftover = upBuffer.subarray(sep + 4);
      if (!/ 200 /.test(statusLine)) {
        client.end('HTTP/1.1 502 Bad Gateway\r\n\r\n');
        upstream.destroy();
        return;
      }
      client.write('HTTP/1.1 200 Connection Established\r\n\r\n');
      if (rest.length) upstream.write(rest);
      if (leftover.length) client.write(leftover);
      upstream.pipe(client);
      client.pipe(upstream);
    };
    upstream.on('data', onUpData);
    upstream.on('error', () => client.destroy());
    client.on('error', () => upstream.destroy());
  };
  client.on('data', onData);
  client.on('error', () => {});
});

server.listen(LISTEN, '127.0.0.1', () => {
  console.log('relay listening on 127.0.0.1:' + LISTEN + ' -> ' + UPSTREAM.host + ':' + UPSTREAM.port);
});
