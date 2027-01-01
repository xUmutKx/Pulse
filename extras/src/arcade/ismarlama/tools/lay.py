"""Lays a page saved by page.js out and writes a picture: python3 lay.py a.html b.html ... -> a.png"""
import sys, weasyprint, fitz
for f in sys.argv[1:]:
    b = weasyprint.HTML(f).write_pdf(); d = fitz.open(stream=b, filetype='pdf'); d[0].get_pixmap(matrix=fitz.Matrix(96/72, 96/72)).save(f.replace('.html', '.lay.png'))
