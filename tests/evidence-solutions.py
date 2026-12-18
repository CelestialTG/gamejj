"""Independently check the record values in the two multi-page puzzles."""
import re
from pathlib import Path
import string
read=lambda name: Path('evidence', name).read_text(encoding='utf-8')
def record(name,pattern):
    found=re.search(pattern,read(name),re.S)
    assert found, (name,pattern)
    return found.groups()
first=record('dispatch-a.html',r'△ (\d\d:\d\d)<br>Letter: ([A-Z])')
time,pulse=record('dispatch-b.html',r'<div class="record">(\d\d:\d\d)<br>([.\-]+)')
assert pulse=='.---'
second=(time,'J')
third=record('relay.js',r'Relay open / (\d\d:\d\d) / Letter ([A-Z])')
fourth=record('dispatch-note.html',r'<div class="record">(\d\d:\d\d)<br>Letter: ([A-Z])')
cipher=''.join(letter for _,letter in sorted((first,second,third,fourth)))
assert ''.join(string.ascii_uppercase[(ord(ch)-65-5)%26] for ch in cipher)=='VEIL'
rows={}
for name in ['bits-a.html','bits-b.html','bits-c.html','bits-note.html']:
    row,left,right=record(name,r'SEAL / CLOCK · ROW (\d+)</span><div class="record">([01]{4}) ([01]{4})')
    rows[int(row)]=left+right
assert sorted(rows)==[1,2,3,4]
word=''.join(chr(int(rows[i][::-1],2)) for i in range(1,5))
assert word=='WAVE'
print('Evidence: two multi-page solutions independently reconstructed from records.')
