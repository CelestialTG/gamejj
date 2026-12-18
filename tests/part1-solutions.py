"""Independently reconstruct the ten chained level answers from the actual records."""
import ast,re,string
from pathlib import Path
source=Path('levels.html').read_text(encoding='utf8')
records=re.findall(r"question:\s*('(?:\\.|[^'])*')\s*,\s*answer:\s*'([A-Z]+)'",source)
assert len(records)==10
questions=[ast.literal_eval(q) for q,_ in records]
expected=[answer for _,answer in records]
abc=string.ascii_uppercase
solved=[]
def check(value):
    assert value==expected[len(solved)],f'level {len(solved)+1}'
    solved.append(value)
def caesar(text,n):return ''.join(abc[(abc.index(c)-n)%26] for c in text)
def vig(text,key):return ''.join(abc[(abc.index(c)-abc.index(key[i%len(key)]))%26] for i,c in enumerate(text))
def column(text,key):
    out=['']*len(key)
    for i,c in zip(sorted(range(len(key)),key=lambda j:(key[j],j)),text):out[i]=c
    return ''.join(out)
check(caesar(re.search(r'\n\n([A-Z]+)\n\n',questions[0]).group(1),1))
check(vig(questions[1].splitlines()[0],solved[0]))
check(caesar(questions[2].splitlines()[0],len(solved[1])))
bytes4=questions[3].splitlines()[0].split();check(''.join(chr(int(v,16)^ord(k)) for v,k in zip(bytes4,solved[2])))
square=['ABCDE','FGHIK','LMNOP','QRSTU','VWXYZ']; pairs=re.findall(r'(\d+) (\d+)',questions[4].splitlines()[0]);off=len(solved[3]);check(''.join(square[int(a)-off-1][int(b)-off-1] for a,b in pairs))
check(column(questions[5].splitlines()[0],solved[4]));check(vig(questions[6].splitlines()[0],solved[5]))
noisy=questions[7].splitlines()[0].replace(' ','');n=sum(c in 'AEIOU' for c in solved[6]);check(noisy[n-1::n][::-1])
sum9=sum(abc.index(c)+1 for c in solved[7]);check(''.join(abc[int(v)-sum9-1] for v in questions[8].splitlines()[0].split()))
pairs=re.findall(r'\((\d+),(\d+)\)',questions[9].splitlines()[0]);check(''.join(solved[int(a)-1][int(b)-1] for a,b in pairs))
print('Part 1: all ten chained cipher answers independently reconstructed from their records.')
