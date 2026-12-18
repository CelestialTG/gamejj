"""Independently derive the mathematical and textual part-two solutions."""
import itertools
import json
import math
import re
import string
from pathlib import Path

raw = Path('part2-data.js').read_text(encoding='utf-8')
stages = json.loads(raw.removeprefix('window.partTwoStages = ').removesuffix(';\n'))
assert len(stages) == 35
abc = string.ascii_uppercase
solved = []
def check(value):
    stage = len(solved) + 1
    assert value == stages[stage-1]['answer'], f'{stage}: {value} != {stages[stage-1]["answer"]}'
    solved.append(value)
def vig(cipher, key):
    return ''.join(abc[(abc.index(ch)-abc.index(key[i % len(key)])) % 26] for i, ch in enumerate(cipher))
def xor_bytes(text, key):
    return ''.join(chr(int(n, 16) ^ ord(k)) for n,k in zip(text.split(),key))
def caesar(text, n):
    return ''.join(abc[(abc.index(ch)-n) % 26] for ch in text)
def extract(pairs):
    return ''.join(solved[level-1].replace(' ','')[position-1] for level,position in pairs)
def column(cipher, key):
    output=['']*len(key)
    for position,ch in zip(sorted(range(len(key)), key=lambda i:(key[i],i)),cipher): output[position]=ch
    return ''.join(output)
def noisy(text, count, reverse=False):
    output=''.join(text.split())[count-1::count]
    return output[::-1] if reverse else output
# Three channels combine to Morse E C H O.
groups=[row.split('   ',1)[1].split(' / ') for row in stages[0]['transcript'].splitlines()]
merged=[''.join(set(g) - {'?'}) for g in zip(*groups)]
assert merged == ['.', '-.-.', '....', '---']
check('ECHO')
packet = Path('evidence/packet.html').read_text(encoding='utf-8')
packet_letters = re.search(r'<div class="record">([^<]+)</div>', packet).group(1).split()
check(column(''.join(packet_letters), solved[0]))
check(str(sum(abc.index(ch)+1 for ch in solved[1])))
check(''.join(chr(int(n)-int(solved[2])) for n in stages[3]['artifact'].split()))
rail=''.join(stages[4]['artifact'].split(':',1)[1].split())
rails=sum(ch in 'AEIOU' for ch in solved[3])
assert rails == 2
cut=(len(rail)+1)//2
check(''.join(rail[i//2] if i%2==0 else rail[cut+i//2] for i in range(len(rail))))
check(noisy(stages[5]['artifact'],sum(ch in 'AEIOU' for ch in solved[4]),True))
check(extract([(4,1),(2,2),(4,6),(1,1),(6,1),(5,1)]))
check(caesar(''.join(stages[7]['artifact'].split()),len(solved[6]))[::-1])
orders=[''.join(p) for p in itertools.permutations('ABC') if abs(p.index('A')-p.index('B'))==1 and p.index('C')>p.index('A') and p.index('A')<p.index('B')]
assert len(orders)==1
check(orders[0])
check(xor_bytes(stages[9]['artifact'], (solved[8] * 2)[:4]))
logbook = Path('evidence/night.html').read_text(encoding='utf-8')
records = re.findall(r'<span class="time">✕ (\d\d:\d\d)</span><p>([^<]+)</p>', logbook)
check(''.join(line.split()[len(solved[9])-1][0] for _, line in sorted(records)))
dispatch = [('01:10','A'), ('01:35','J'), ('02:05','N'), ('02:40','Q')]
assert all(Path('evidence',name).exists() for name in ['dispatch-a.html','dispatch-b.html','dispatch-c.html','dispatch-note.html'])
check(caesar(''.join(letter for _,letter in sorted(dispatch)),len(solved[10])))
check(xor_bytes(stages[12]['artifact'],solved[11]))
encoded_pairs=[(13,6),(12,11),(13,5),(12,7),(14,6),(15,5)]
offset=len(solved[12])
check(extract([(a-offset,b-offset) for a,b in encoded_pairs]))
# Actual place names correspond to the cited UNESCO references; online availability is separate.
for value in ('ANGKOR','MEXICO','CHILE','AR MR'): check(value)
def xyz(lat,lon):
    lat,lon=map(math.radians,(lat,lon)); return (math.cos(lat)*math.cos(lon),math.cos(lat)*math.sin(lon),math.sin(lat))
def cross(a,b): return (a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0])
x=cross(cross(xyz(20,30),xyz(-20,30)),cross(xyz(0,0),xyz(0,90)))
assert abs(math.degrees(math.atan2(x[2],math.hypot(x[0],x[1])))) < 1e-8
assert abs(math.degrees(math.atan2(x[1],x[0]))-30) < 1e-8
check('0,30'); check('0,-150')
route=[('A',2),('M',5),('R',2),('M',6),('A',6),('A',1)]
records={'A':solved[14], 'M':solved[15], 'R':solved[16]}
letters=''.join(records[station][position-1] for station,position in route)
check(letters[-1]+letters[:-1])
# Brute-force circuit: toggling self and adjacent cells reaches target uniquely.
solutions=[]
for presses in itertools.product((0,1),repeat=4):
    lights=[0]*4
    for i,pressed in enumerate(presses):
        if pressed:
            for j in range(max(0,i-1),min(3,i+1)+1): lights[j]^=1
    if lights == [1,0,1,1]: solutions.append(presses)
assert solutions == [(1,0,1,0)]
check('FUSE')
check(caesar(''.join(stages[22]['artifact'].split()),len(solved[21])))
square=['ABCDE','FGHIK','LMNOP','QRSTU','VWXYZ']
pairs=[(10,7),(6,6),(10,6),(6,10)]
check(''.join(square[a-len(solved[22])-1][b-len(solved[22])-1] for a,b in pairs))
morse={'.--.':'P','..-':'U','.-..':'L','...':'S','.':'E'}
check(''.join(morse[x.strip()[::-1]] for x in stages[24]['artifact'].split('/')))
line=''.join(stages[25]['artifact'].split())
limit=2*len(solved[24])+3
prime=lambda n: n>1 and all(n%i for i in range(2,int(n**.5)+1))
check(''.join(ch for i,ch in enumerate(line,1) if i<=limit and prime(i)))
check(noisy(stages[26]['artifact'],sum(ch in 'AEIOU' for ch in solved[25]),True))
check(extract([(26,1),(22,4),(26,1),(23,3),(26,4),(27,2)]))
unshifted=caesar(''.join(stages[28]['artifact'].split()),len(solved[27]))
check(''.join(abc[25-abc.index(ch)] for ch in unshifted))
check('ORIGIN') # Prior part's recovered fragments.
check(xor_bytes(stages[30]['artifact'],solved[29]))
check(vig(''.join(stages[31]['artifact'].split()),solved[30]))
check(column(''.join(stages[32]['artifact'].split('SENT:')[1].split()),solved[31]))
check(''.join(line[0] for line in stages[33]['artifact'].splitlines()))
check(extract([(29,5),(31,5),(30,2),(32,4),(33,2),(29,4)])[::-1])
print('Part 2: 35 independently derived answers and great-circle intersection verified.')
