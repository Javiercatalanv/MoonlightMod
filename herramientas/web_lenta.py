"""Sirve una carpeta despacio, para alcanzar a ver el avance.  web_lenta.py <puerto> <carpeta>"""
import functools, http.server, sys, time

class Lenta(http.server.SimpleHTTPRequestHandler):
    def copyfile(self, entra, sale):
        while balde := entra.read(32 * 1024):
            sale.write(balde)
            time.sleep(0.2)

http.server.ThreadingHTTPServer(('127.0.0.1', int(sys.argv[1])), functools.partial(Lenta, directory=sys.argv[2])).serve_forever()
