window.partThreeStages = [
  {
    "title": "FIRST LIGHT",
    "story": "The dark receiver has remembered a colour.",
    "prompt": "Read the reflected word in the opposite direction.",
    "artifact": "T H G I L",
    "answer": "LIGHT",
    "hint": "Start at the rightmost letter."
  },
  {
    "title": "A COLOUR IN MORSE",
    "story": "A pulse is no longer monochrome.",
    "prompt": "Each slash separates one Morse letter. Enter the English colour.",
    "artifact": "-... / .-.. / ..- / .",
    "answer": "BLUE",
    "hint": "The first group is B."
  },
  {
    "title": "WEIGHT",
    "story": "The receiver measures letters as numbers.",
    "prompt": "Using A=1 through Z=26, add the four values.",
    "artifact": "C A B F",
    "answer": "12",
    "hint": "C=3 and F=6."
  },
  {
    "title": "SMALL KEY",
    "story": "A four-byte fragment contains three letters and a space for a key.",
    "prompt": "Read these hexadecimal values as ASCII character codes.",
    "artifact": "4B 45 59",
    "answer": "KEY",
    "hint": "Hexadecimal 4B is decimal 75, or ASCII K."
  },
  {
    "title": "COMPASS",
    "story": "The first direction is written backwards.",
    "prompt": "Reverse the order of the letters.",
    "artifact": "H T R O N",
    "answer": "NORTH",
    "hint": "Start at N."
  },
  {
    "title": "FOUR MESSAGES",
    "story": "Four listeners sent their lines at different times.",
    "prompt": "Open the message board. Put the four cards in chronological order using their timestamps, then read the initial letter of each message.",
    "artifact": "MESSAGE BOARD / FOUR CARDS\nEarliest → latest → initials",
    "answer": "STAR",
    "hint": "The earliest message is at 01:00. The Earlier and Later buttons let you move the cards.",
    "resource": "evidence/messages.html",
    "resourceLabel": "OPEN THE MESSAGE BOARD"
  },
  {
    "title": "TWO VOICES",
    "story": "The receiver counts a word.",
    "prompt": "How many vowels A, E, I, O, U are in SILENT? Enter a number.",
    "artifact": "S I L E N T",
    "answer": "2",
    "hint": "Count I and E."
  },
  {
    "title": "PRIME SIGNAL",
    "story": "Some positions are noise.",
    "prompt": "Ignore spaces. Read letters at prime-numbered positions, counting from 1.",
    "artifact": "X S U X N",
    "answer": "SUN",
    "hint": "The prime positions here are 2, 3 and 5."
  },
  {
    "title": "BROKEN REFLECTION",
    "story": "The reflected message fractured into four rotating shards.",
    "prompt": "Open the reflection. Align the arrows on all four shards by rotating them. Read the revealed letters in reading order and reverse them before entering the answer.",
    "artifact": "REFLECTION / FOUR SHARDS\nAlign → read → reverse",
    "answer": "MOON",
    "hint": "Each click or keyboard activation turns a shard clockwise. All arrows must point up.",
    "resource": "evidence/shards.html",
    "resourceLabel": "OPEN THE SHARDS"
  },
  {
    "title": "ONE STEP",
    "story": "A small shift locks the first window.",
    "prompt": "Each letter was shifted one position forward in the alphabet. Undo that shift.",
    "artifact": "E P P S",
    "answer": "DOOR",
    "hint": "E becomes D.",
    "fragment": "THE LIGHT WAS INTENTIONAL."
  },
  {
    "title": "THE MISSING HOUR",
    "story": "The first window opens onto an archive. Thirty doors survived the blackout, but not all of them lead to books.",
    "prompt": "Open the archive. Gather the fragments of both keys and discover the third. Enter all three keys here in the order established by the archive.",
    "artifact": "THIRTY DOORS / FIVE THOUSAND BOOKS\nFragments → keys → transmit",
    "answer": "CLOCK",
    "hint": "The archive has 25 real sections. The books explain their own ciphers. Keep notes of labels and positions.",
    "archiveKeys": true,
    "resource": "evidence/library.html",
    "resourceLabel": "OPEN THE ARCHIVE"
  },
  {
    "title": "THE BIT ARCHIVE",
    "story": "The next transmission was broken between four rooms. Someone left decoy records in each one.",
    "prompt": "Open the bit archive and search all four rooms. In each room, take the record sealed with the archive seal recovered at stage 11. Restore the numbered byte rows, reverse each row’s eight bits, and set the reconstruction board. Enter the word it reveals.",
    "artifact": "BIT ARCHIVE / FOUR ROOMS\nSeal → numbered rows → reverse → reconstruction board",
    "answer": "WAVE",
    "hint": "The archive seal from stage 11 names the correct seal. The board uses 1 for an on switch and 0 for an off switch. The fourth room includes a link beneath its QR.",
    "resource": "evidence/bit-archive.html",
    "resourceLabel": "OPEN THE BIT ARCHIVE"
  },
  {
    "title": "STREAM",
    "story": "The carrier is encrypted with a word from the previous block.",
    "prompt": "Use the archive seal recovered at stage 11 as a repeating Vigenère key, A=0 through Z=25. Subtract the key letters from the ciphertext.",
    "artifact": "T T J G B",
    "answer": "RIVER",
    "hint": "Use CLOCK as the five-letter key."
  },
  {
    "title": "SUM OF CURRENT",
    "story": "The signal gives a number, not a word.",
    "prompt": "Using A=1 through Z=26, sum the letters of your answer to stage 13.",
    "artifact": "R=18 · I=9 · V=22 · E=5",
    "answer": "72",
    "hint": "The previous word has two Rs."
  },
  {
    "title": "ONE BYTE",
    "story": "The next transmission was XORed with a single value.",
    "prompt": "XOR each hexadecimal byte with the integer obtained at stage 14, then decode the results as ASCII.",
    "artifact": "07 1A 0A 01 1C",
    "answer": "ORBIT",
    "hint": "The key is decimal 72, or hexadecimal 48."
  },
  {
    "title": "TWO TRACKS",
    "story": "A word was split into two tracks.",
    "prompt": "The sender placed alternating letters on the top and bottom rails, beginning at the top, then joined the top row followed by the bottom. Restore the four-letter word.",
    "artifact": "L M A P",
    "answer": "LAMP",
    "hint": "For four letters, positions 1 and 3 form the first half."
  },
  {
    "title": "REVERSED ALPHABET",
    "story": "The record used a mirrored alphabet and reversed its output.",
    "prompt": "Reverse this ciphertext, then substitute A↔Z, B↔Y, and so on.",
    "artifact": "L S X V",
    "answer": "ECHO",
    "hint": "Reversing yields VXSL; the alphabet mirror is its own inverse."
  },
  {
    "title": "FOUR LOGS",
    "story": "Four cards lost their times but kept their symbols.",
    "prompt": "Put the cards in chronological order. D is last; B is immediately after C; A is before C. Read the symbols of the ordered cards.",
    "artifact": "A → T    B → D\nC → I    D → E",
    "answer": "TIDE",
    "hint": "C and B form an adjacent pair, with A somewhere before C."
  },
  {
    "title": "GREAT CIRCLES",
    "story": "Two drawn paths cross on the recovered globe.",
    "prompt": "Use the two complete great circles through A/B and C/D. Choose their intersection in the eastern hemisphere. Enter signed decimal latitude,longitude.",
    "artifact": "A (20, {MERIDIAN})   B (−20, {MERIDIAN})\nC (0, 0)    D (0, 90)\nNorth and east are positive.",
    "answer": "{CROSSING}",
    "hint": "The A/B circle follows a meridian; C/D follow the equator.",
    "mode": "geo"
  },
  {
    "title": "ANCHOR",
    "story": "The six recordings identify an anchor word.",
    "prompt": "Read the indicated letter of each prior answer. Each pair is (stage, position), starting at 1.",
    "artifact": "(16,2) (5,1) (11,1) (1,4) (15,1) (13,1)",
    "answer": "ANCHOR",
    "hint": "Use your recovered notes; stage 16 is the word from two tracks.",
    "fragment": "THE COLOUR CAME FROM A FILTER."
  },
  {
    "title": "CARRIER KEY",
    "story": "The anchor is the key to a repeated cipher.",
    "prompt": "Decrypt with Vigenère using the answer to stage 20. A=0 through Z=25; subtract key values.",
    "artifact": "S V I U O C",
    "answer": "SIGNAL",
    "hint": "The six-letter key is your previous answer."
  },
  {
    "title": "BYTE MASK",
    "story": "The next message is masked byte by byte.",
    "prompt": "XOR each hexadecimal byte with the ASCII byte of the corresponding letter of stage 21, then read ASCII.",
    "artifact": "1E 08 13 1C 08 14",
    "answer": "MATRIX",
    "hint": "The first mask byte is ASCII S, hexadecimal 53."
  },
  {
    "title": "THREE RAILS",
    "story": "The archive word was written in a zigzag.",
    "prompt": "Count vowels in the previous answer, add one, and use that many rails. The sender wrote diagonally down and up, then concatenated the rails. Recover the original seven-letter word.",
    "artifact": "A I R H V C E",
    "answer": "ARCHIVE",
    "hint": "The key word has two vowels; use three rails."
  },
  {
    "title": "SHIFTED RECORD",
    "story": "The archive sends another encoded word.",
    "prompt": "Reverse the Caesar shift by the length of your answer to stage 23.",
    "artifact": "W L Y B",
    "answer": "PERU",
    "hint": "The key has seven letters."
  },
  {
    "title": "QUIET TRANSMISSION",
    "story": "A four-letter place becomes a repeating key.",
    "prompt": "Use the previous answer as a Vigenère key; A=0 to Z=25. Subtract to decode.",
    "artifact": "H M C Y C X",
    "answer": "SILENT",
    "hint": "Repeat the four-letter key until it covers six letters."
  },
  {
    "title": "SQUARE OFFSET",
    "story": "Every coordinate digit has the same added value.",
    "prompt": "Subtract the length of stage 25 from each number; read each resulting pair as row then column in the square. I and J share a cell.",
    "artifact": "7 8 / 7 11 / 7 7 / 7 9 / 9 10 / 9 9\n\nA B C D E\nF G H I K\nL M N O P\nQ R S T U\nV W X Y Z",
    "answer": "BEACON",
    "hint": "The previous answer has six letters; the first restored pair is (1,2)."
  },
  {
    "title": "ANTIPODE",
    "story": "The receiver returns to its earlier intersection.",
    "prompt": "Find the antipode of the answer to stage 19. Enter signed decimal latitude,longitude in the range −180 to 180.",
    "artifact": "LATITUDE → opposite sign\nLONGITUDE → opposite meridian",
    "answer": "{ANTIPODE}",
    "hint": "The second intersection is 180 degrees around the equator.",
    "mode": "antipode"
  },
  {
    "title": "SHIFT FROM THE MAP",
    "story": "The opposite meridian determines the shift.",
    "prompt": "Add the decimal digits in the magnitude of the longitude from stage 27. The sender shifted every letter forward by that sum. Undo the shift.",
    "artifact": "{SHIFT_CIPHER}",
    "answer": "THREAD",
    "hint": "Ignore the sign and add the digits of the longitude.",
    "mode": "map-shift"
  },
  {
    "title": "INTERFERENCE",
    "story": "A word is hidden in hexadecimal noise.",
    "prompt": "XOR each hex byte with the corresponding ASCII byte of your answer to stage 28, then read ASCII.",
    "artifact": "07 00 13 01 0E 13",
    "answer": "SHADOW",
    "hint": "The key has six letters."
  },
  {
    "title": "LAST CARRIER",
    "story": "The receiver listens through the shadow.",
    "prompt": "Decrypt the ciphertext using stage 29 as a repeating Vigenère key, A=0 to Z=25.",
    "artifact": "D P S W S J",
    "answer": "LISTEN",
    "hint": "Subtract the six key letters modulo 26.",
    "fragment": "THE RECORD SURVIVED IN MANY COPIES."
  },
  {
    "title": "DIAGONAL MEMORY",
    "story": "The records have been shuffled.",
    "prompt": "Order the six rows by their numeric labels. From row n take its nth letter, counting from 1. Read the selected letters in order.",
    "artifact": "4  ABCODE\n2  AECDEF\n6  ABCDEY\n1  MABCDE\n5  ABCDRE\n3  ABMCDE",
    "answer": "MEMORY",
    "hint": "The first ordered row begins with M; the second row contributes its second letter."
  },
  {
    "title": "DUPLICATE COLUMNS",
    "story": "The message was reordered under a six-letter key.",
    "prompt": "Use the answer to stage 31 as the key above six cells. Sort key letters alphabetically; for equal letters use their left-to-right order. Fill the original cells using the transmitted letters in that sorted order, then read in original order.",
    "artifact": "I M R R O R",
    "answer": "MIRROR",
    "hint": "The key has two M characters; the first M sorts before the second."
  },
  {
    "title": "ENCODED GRID",
    "story": "The next word is addressed by rows and columns.",
    "prompt": "Subtract the length of stage 32 from each number. Read each resulting pair as row and column in the square. I and J share a cell.",
    "artifact": "9 10 / 10 8 / 8 10 / 8 8 / 8 10 / 9 9\n\nA B C D E\nF G H I K\nL M N O P\nQ R S T U\nV W X Y Z",
    "answer": "ORIGIN",
    "hint": "Subtract six from both numbers in every pair."
  },
  {
    "title": "THE MESSENGER",
    "story": "The origin is a key, not a location.",
    "prompt": "XOR each hex byte with the corresponding ASCII character of stage 33, then decode the bytes as ASCII.",
    "artifact": "1D 17 05 06 10",
    "answer": "RELAY",
    "hint": "Use the first five characters of the previous answer."
  },
  {
    "title": "ABSOLUTE RECORD",
    "story": "A final record points backwards across all previous rings.",
    "prompt": "Subtract the length of stage 34 from BOTH numbers in every pair. Each restored pair is (stage, 1-based letter position). Read them in order.",
    "artifact": "(26,6) (28,12) (16,6) (18,6) (9,7) (23,6)",
    "answer": "SECRET",
    "hint": "The previous word has five letters; the first restored pair is (21,1).",
    "fragment": "NO SINGLE LISTENER HELD THE WHOLE MESSAGE."
  },
  {
    "title": "CONTROL I",
    "story": "The first control record checks whether the earlier words survived.",
    "prompt": "Subtract the length of stage 35 from BOTH numbers in every pair. Each restored pair is (stage, letter position), starting at 1. Read them in order.",
    "artifact": "(8,7) (7,7) (7,8) (11,7) (10,7)",
    "answer": "BLINK",
    "hint": "Stage 35 has six letters; the first restored pair is (2,1)."
  },
  {
    "title": "CONTROL II",
    "story": "The second control record is mirrored and changes the order of its coordinates.",
    "prompt": "Read the pairs from right to left. Each pair is (letter position, stage), not the other way around. Extract letters from your notes.",
    "artifact": "(4,6) (2,4) (2,6) (3,6) (1,12)",
    "answer": "WATER",
    "hint": "The last pair on screen is read first and means stage 12, letter 1."
  },
  {
    "title": "CONTROL III",
    "story": "The third record masks its coordinates with the last answer.",
    "prompt": "Subtract the length of stage 37 from BOTH numbers in each pair. Each restored pair is (letter position, stage). Extract the letters from left to right.",
    "artifact": "(6,26) (6,23) (7,26) (11,26) (6,35)",
    "answer": "STILL",
    "hint": "Stage 37 has five letters; the first restored pair is (1,21)."
  },
  {
    "title": "CONTROL IV",
    "story": "The fourth record tests ordering when a key has duplicate letters.",
    "prompt": "Use stage 38 as a five-letter column key. Fill original positions in alphabetical key order, resolving ties from left to right. Read the positions in their original order.",
    "artifact": "R T H N O",
    "answer": "NORTH",
    "hint": "The key has two Ls. The left L sorts before the right L."
  },
  {
    "title": "CONTROL V / THE LAST TRANSMISSION",
    "story": "One final transmission was written for your receiver alone. It uses the earlier map, recovered words, and a broken route through three rails.",
    "prompt": "Recover the key by reading (stage, letter position): (21,1) (23,7) (11,1) (13,1) (4,2) (18,1). Then reverse the ciphertext below. Subtract the sum of the digits in the positive longitude from stage 19 from every letter (Caesar shift). Decrypt the result using your recovered key as a repeating Vigenère key (A=0, subtract key letters). Finally reconstruct the plaintext from a zigzag rail-fence: the number of rails equals two plus the number of vowels in stage 38. The sender started at the top, went down and up, then joined the rows. Enter the recovered English word.",
    "artifact": "YOUR RECEIVER / ENCRYPTED RECORD\n{FINAL_CIPHER}\n\nOrder of recovery: reverse → Caesar → Vigenère → rail-fence.\nWrap letters around A–Z. All positions start at 1.",
    "answer": "THRESHOLD",
    "hint": "The six extracted letters form a previous answer. Your longitude belongs to stage 19, not its antipode. Stage 38 has one vowel, so use three rails.",
    "fragment": "THE RECEIVER IS AWAKE."
  }
];
