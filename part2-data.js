window.partTwoStages = [
  {
    "title": "THREE COPIES",
    "story": "The receiver finds three versions of the same damaged transmission.",
    "prompt": "Three damaged versions of one transmission survived. Listen to the recordings and recover the four missing-or-present Morse groups. Combine the copies and enter the decoded word.",
    "artifact": "CHANNEL A / B / C\nFour letter slots per recording.\nA lost slot is silence.",
    "answer": "ECHO",
    "hint": "Combine the recordings slot by slot. The first complete group is a single dot. The text transcript is available below the players.",
    "mode": "audio",
    "transcript": "A   . / -.-. / ? / ---\nB   ? / ? / .... / ---\nC   . / -.-. / .... / ?"
  },
  {
    "title": "THE CROSSROAD",
    "story": "The receiver points to an archive room containing two copies. Only one belongs to the signal.",
    "prompt": "Open the archive room. Find the copy marked with your previous answer, then follow its small square to the folded packet. Recover the original four-letter word using the packet’s instructions.",
    "artifact": "ARCHIVE / TWO COPIES\nPrevious answer → copy mark → square → packet",
    "answer": "TIDE",
    "hint": "Your previous answer names the correct copy. If you cannot scan the square, open the destination link beneath it.",
    "resource": "evidence/crossroad.html",
    "resourceLabel": "OPEN THE ARCHIVE ROOM"
  },
  {
    "title": "THE WEIGHT OF LETTERS",
    "story": "The receiver measures a word as a number.",
    "prompt": "Using A=1 through Z=26, add the values of all letters in your previous answer. Enter the sum.",
    "artifact": "A=1 · B=2 · … · Z=26",
    "answer": "38",
    "hint": "The previous word has four letters. Add all four values."
  },
  {
    "title": "SHIFTED BYTES",
    "story": "A row of numbers arrives with a constant bias.",
    "prompt": "Subtract your previous answer from each decimal number. Interpret the results as decimal ASCII character codes.",
    "artifact": "121  111  109  116  103  114",
    "answer": "SIGNAL",
    "hint": "The first subtraction gives 83, the ASCII code for S."
  },
  {
    "title": "THE RAILS",
    "story": "The carrier was split across parallel tracks before transmission.",
    "prompt": "Count the vowels in your previous answer. Write the original word one letter at a time, alternating between that many rails, starting at the top. The sender joined the rows from top to bottom. Reconstruct the original word.",
    "artifact": "TRANSMITTED ROWS: T A E R C",
    "answer": "TRACE",
    "hint": "The previous answer has two vowels. For a five-letter word, the top rail contains three letters."
  },
  {
    "title": "REVERSED CURRENT",
    "story": "An instruction appears backwards inside the carrier.",
    "prompt": "Count the vowels in your previous answer. Ignore spaces, take every nth character of the sequence below, counting from 1, then reverse the extracted string.",
    "artifact": "X H X T X R X O X N",
    "answer": "NORTH",
    "hint": "The previous word has two vowels. Take positions 2, 4, 6 and so on."
  },
  {
    "title": "FIRST FRAGMENT",
    "story": "The receiver can now isolate the first part of the message.",
    "prompt": "Each pair is (stage, letter position), numbered from 1. Ignore spaces in answers. Extract the letters in the given order.",
    "artifact": "(4,1) (2,2) (4,6) (1,1) (6,1) (5,1)",
    "answer": "SILENT",
    "hint": "Use your recorded answers. Stage 2 is the second answer in this chapter.",
    "fragment": "WE SENT THE SIGNAL."
  },
  {
    "title": "LOCKED INDEX",
    "story": "Someone hid the archive behind the receiver’s output.",
    "prompt": "The operator reversed the original word, then shifted every letter forward by the length of your previous answer. Undo both transformations.",
    "artifact": "K B O N I X G",
    "answer": "ARCHIVE",
    "hint": "First shift each letter backward by six places, then reverse the resulting string."
  },
  {
    "title": "ORDER OF EVENTS",
    "story": "Three log cards lost their timestamps. The operator left three comparisons.",
    "prompt": "Each card has a different timestamp: 03:10, 04:20 or 05:30. Use all three observations to determine the order, earliest first. Enter the three card IDs without spaces.",
    "artifact": "• A and B occupy consecutive times.\n• C is later than A.\n• A is earlier than B.",
    "answer": "ABC",
    "hint": "Try placing A in the middle time, then test all three observations."
  },
  {
    "title": "THE WRONG DOOR",
    "story": "The operator left a four-letter label.",
    "prompt": "XOR each hexadecimal byte with the corresponding ASCII byte of the previous answer, repeating it as needed. Read the result as ASCII.",
    "artifact": "05  0D  0C  13",
    "answer": "DOOR",
    "hint": "Use the three letters of the previous answer as a repeating key; the first result is ASCII D."
  },
  {
    "title": "THE NIGHT LOG",
    "story": "Several loose notes were filed under the same night.",
    "prompt": "Open the logbook. Find the five notes with red crosses and put them in chronological order. Use the length of your previous answer as a word position, then read the first letters of those five selected words.",
    "artifact": "LOGBOOK / FIVE MARKED NOTES\nTime → word position → first letters",
    "answer": "NIGHT",
    "hint": "The previous answer has four letters. Ignore the notes with circles.",
    "resource": "evidence/night.html",
    "resourceLabel": "OPEN THE LOGBOOK"
  },
  {
    "title": "THE FOUR DISPATCHES",
    "story": "Four witnesses scattered a single word through the night. Each left one character and a time.",
    "prompt": "Open the four stations. Find all four timestamps and characters, sort them from earliest to latest, and shift each character backward by the length of your previous answer. Enter the reconstructed word.",
    "artifact": "FOUR STATIONS\nFind → sort by time → undo the shift",
    "answer": "VEIL",
    "hint": "The relay has two switches on. The last station contains a QR; use its fallback link if needed. The previous answer has five letters.",
    "resource": "evidence/dispatch.html",
    "resourceLabel": "OPEN THE FOUR STATIONS"
  },
  {
    "title": "XOR RECORD",
    "story": "A byte-level note was concealed under the veil.",
    "prompt": "XOR each hexadecimal byte with the ASCII byte of the corresponding letter of your previous four-letter answer. Convert the resulting bytes from ASCII.",
    "artifact": "1A  04  04  1C",
    "answer": "LAMP",
    "hint": "For the first byte, 0x1A XOR ASCII V gives 0x4C."
  },
  {
    "title": "ARCHIVE FRAGMENT",
    "story": "The recovered note points back to six prior answers.",
    "prompt": "The operator added the length of your previous answer to BOTH numbers in every pair. Remove the offset. Each restored pair is (absolute stage number, letter position), starting at 1. Read the letters in order.",
    "artifact": "(13,6) (12,11) (13,5) (12,7) (14,6) (15,5)",
    "answer": "BEACON",
    "hint": "The previous answer has four letters. The first restored pair is (9,2).",
    "fragment": "THE RECORD WAS ALTERED."
  },
  {
    "title": "THE EASTERN RECORD",
    "story": "Three new fictional echoes are pinned to real places; no visit is needed.",
    "prompt": "One site is in the northern and eastern hemispheres. Identify that station using the table, then use its reference to find the name of the wider archaeological site. Enter the English name.",
    "artifact": "A   13.439,  103.868\nM   20.683,  −88.569\nR  −27.074, −109.366",
    "answer": "ANGKOR",
    "hint": "Only station A has positive latitude and positive longitude. Its UNESCO reference names the wider site."
  },
  {
    "title": "THE MAYA RECORD",
    "story": "The second echo stands in the northern and western hemispheres.",
    "prompt": "Find the matching station in the table, then identify its country using the reference. Enter the English country name.",
    "artifact": "A   13.439,  103.868\nM   20.683,  −88.569\nR  −27.074, −109.366",
    "answer": "MEXICO",
    "hint": "The matching site is Chichén Itzá on the Yucatán peninsula."
  },
  {
    "title": "THE ISLAND RECORD",
    "story": "The third echo belongs to an island in the southern and western hemispheres.",
    "prompt": "Identify the matching station and its island, then enter the English name of the country in which the park is located.",
    "artifact": "A   13.439,  103.868\nM   20.683,  −88.569\nR  −27.074, −109.366",
    "answer": "CHILE",
    "hint": "The reference identifies the site as Rapa Nui National Park."
  },
  {
    "title": "CROSSING THE EQUATOR",
    "story": "Pairs of echoes bracket the equator.",
    "prompt": "Using the station table, find the two pairs whose endpoints have opposite signs of latitude. Alphabetise letters inside each pair, sort the pairs alphabetically, and separate with a space.",
    "artifact": "A   13.439,  103.868\nM   20.683,  −88.569\nR  −27.074, −109.366",
    "answer": "AR MR",
    "hint": "Only R lies in the southern hemisphere."
  },
  {
    "title": "TWO GREAT CIRCLES",
    "story": "The map draws two complete circles around the Earth.",
    "prompt": "Construct the great circle through A and B, and the great circle through C and D. Choose their intersection in the eastern hemisphere. Enter latitude,longitude as signed decimal degrees.",
    "artifact": "A  (20, 30)    B  (−20, 30)\nC  (0, 0)      D  (0, 90)\nNorth/east are positive.",
    "answer": "0,30",
    "hint": "The first circle follows a meridian; the second is the equator."
  },
  {
    "title": "THE OTHER SIDE",
    "story": "Every pair of great circles has two antipodal intersections.",
    "prompt": "Find the antipode of your previous answer. Enter signed decimal latitude,longitude in the range −180 to 180.",
    "artifact": "latitude → opposite sign\nlongitude → opposite meridian",
    "answer": "0,-150",
    "hint": "The antipode of 30° E is 150° W."
  },
  {
    "title": "MAP FRAGMENT",
    "story": "The physical sites were never transmitters. The map is a mask.",
    "prompt": "Use your answers for the three geographical records as A, M and R respectively. Each marker gives a record and a 1-based letter position. Read the markers, then move the last letter to the front.",
    "artifact": "A2  M5  R2  M6  A6  A1",
    "answer": "ANCHOR",
    "hint": "For A, use your answer to stage 15. The extracted string needs a one-place rotation.",
    "fragment": "THE LOCATIONS WERE REFLECTIONS."
  },
  {
    "title": "POWER THE PANEL",
    "story": "A circuit waits behind the map.",
    "prompt": "Each switch toggles itself and its immediate neighbours. From 0000, reach 1011. A word appears only while the target is lit; enter that word.",
    "artifact": "TARGET  1 0 1 1\nSTART   0 0 0 0",
    "answer": "FUSE",
    "hint": "Try working backwards from the right edge. You can reset the switches.",
    "mode": "panel"
  },
  {
    "title": "GEARS",
    "story": "The circuit turns the alphabet by a fixed number.",
    "prompt": "Decrypt the Caesar ciphertext. The forward shift equals the length of your previous answer.",
    "artifact": "G P S G O",
    "answer": "CLOCK",
    "hint": "The power word has four letters."
  },
  {
    "title": "THE SQUARE",
    "story": "A coordinate grid is hidden behind the clock.",
    "prompt": "Subtract the length of your previous answer from each number. Read each resulting pair as row then column in the square. I and J share one cell.",
    "artifact": "10 7 / 6 6 / 10 6 / 6 10\n\nA B C D E\nF G H I K\nL M N O P\nQ R S T U\nV W X Y Z",
    "answer": "WAVE",
    "hint": "The previous answer has five letters. The first pair becomes row 5, column 2."
  },
  {
    "title": "REVERSED CARRIER",
    "story": "The machine reverses each burst before transmission.",
    "prompt": "Reverse the order of marks inside each group, then decode the resulting groups as Morse letters. Slashes separate letters.",
    "artifact": ".--. / -.. / ..-. / ... / .",
    "answer": "PULSE",
    "hint": "The second group becomes ..- when reversed."
  },
  {
    "title": "PRIME POSITIONS",
    "story": "The operator hid a message in a row of noise.",
    "prompt": "Remove spaces. Starting at position 1, take characters at prime-numbered positions no greater than twice the length of your previous answer plus three.",
    "artifact": "X M A X T X R X X X I X X",
    "answer": "MATRIX",
    "hint": "The limit is 13; 1 is not a prime number."
  },
  {
    "title": "THE LOOP",
    "story": "A second noisy line must be read in reverse.",
    "prompt": "Count the vowels in your previous answer. Remove spaces, take every nth character, then reverse the result.",
    "artifact": "X E X L X C X Y X C",
    "answer": "CYCLE",
    "hint": "The previous answer has two vowels. The extracted text is reversed."
  },
  {
    "title": "MEMORY FRAGMENT",
    "story": "The machine has remembered six words.",
    "prompt": "Each pair is (absolute stage number, letter position), starting at 1. Read the indicated letters in order.",
    "artifact": "(26,1) (22,4) (26,1) (23,3) (26,4) (27,2)",
    "answer": "MEMORY",
    "hint": "Stage 22 is the word the circuit displayed.",
    "fragment": "THE MACHINE WAS BUILT TO REMEMBER."
  },
  {
    "title": "BEGINNING",
    "story": "Four fragments have been recovered. The operator used a mirrored alphabet.",
    "prompt": "The sender first substituted each original letter using A↔Z, B↔Y and so on, then shifted the result forward by the length of your previous answer. Undo both operations.",
    "artifact": "A X O N M",
    "answer": "FIRST",
    "hint": "Undo a forward shift of six first. The resulting alphabet substitution is its own inverse."
  },
  {
    "title": "BEFORE THE SIGNAL",
    "story": "The recovered record points to the end of the first part.",
    "prompt": "What word was assembled from the six geographic fragments immediately before this part opened?",
    "artifact": "_ _ _ _ _ _",
    "answer": "ORIGIN",
    "hint": "The letters were O · R · I · G · I · N."
  },
  {
    "title": "THE REQUEST",
    "story": "The sender repeats an earlier instruction at the byte level.",
    "prompt": "XOR each hexadecimal byte with the ASCII value of the corresponding letter of your previous answer. Read the output as ASCII.",
    "artifact": "03  1B  1A  13  0C  00",
    "answer": "LISTEN",
    "hint": "A byte XOR itself is zero. The sixth result uses the sixth key letter."
  },
  {
    "title": "MULTIPLE VOICES",
    "story": "The receiver finds overlapping sources, not a single sender.",
    "prompt": "Decrypt the ciphertext using the previous answer as a repeating Vigenère key. A=0 … Z=25.",
    "artifact": "G W A V I F",
    "answer": "VOICES",
    "hint": "Subtract the six letters of the key from the ciphertext."
  },
  {
    "title": "THE KEEPER",
    "story": "The voices wrote a label under a key and reordered its columns.",
    "prompt": "Write your previous answer as the key above six empty cells. Sort the key letters alphabetically and fill the cells in that order using the sent letters. Then read in the original order.",
    "artifact": "SENT: P E E E R K",
    "answer": "KEEPER",
    "hint": "The key contains six different letters. Fill original positions in key-sorted order."
  },
  {
    "title": "THE RELAY",
    "story": "The archive finally identifies the operator.",
    "prompt": "The previous answer opens a note. Read the first letter of each line.",
    "artifact": "Records were copied, not erased.\nEach listener guarded a fragment.\nListening kept the route alive.\nA single voice could not restore it.\nYou are now part of it.",
    "answer": "RELAY",
    "hint": "Read the initial letters from top to bottom."
  },
  {
    "title": "THE LAST WORD",
    "story": "Five layers converge in the receiver.",
    "prompt": "Each pair is (letter position, absolute stage number). Extract the letters in the listed order, then reverse the result. Positions start at 1.",
    "artifact": "(5,29) (5,31) (2,30) (4,32) (2,33) (4,29)",
    "answer": "SECRET",
    "hint": "The pair (5,29) points to the fifth letter of stage 29. Reverse the six extracted letters.",
    "fragment": "THE OPERATOR WAS A RELAY OF LISTENERS."
  }
];
