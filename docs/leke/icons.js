/* Every mark of the book, drawn by hand for it. */
const IC=(()=>{const s=(d,f='')=>'<svg viewBox="0 0 48 48" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round">'+d+(f?'<g fill="currentColor" stroke="none">'+f+'</g>':'')+'</svg>',D='M0-7C3.500-2 5 .5 5 3.500A5 5 0 0 1-5 3.500C-5 .5-3.500-2 0-7Z',dr=(x,y,k=1)=>'<path transform="translate('+x+' '+y+') scale('+k+')" d="'+D+'"/>';
return{
w1:s('<path d="M7 13h34l-1 23H8Z M7 13l17 13 17-13 M8 36l11-12 M40 36L29 24"/>',dr(24,35,.9)),
w2:s('<path d="M3 17l9-3 9 4 5-3 8 1 11-3 M3 31l7 1 8 7q3 2 5-1 3 2 5-2 3 1 4-3 4 0 3-4l-9-8-6 4q-4 1-4-3l6-6 M45 29l-9 1"/>'),
w3:s('<path d="M6 27h36l-5 12H12Z M24 27V8 M24 10q11 3 10 13H24 M21 12q-9 4-8 11h8 M3 43q4-3 8 0t8 0 8 0 8 0 8 0"/>',dr(24,34,.7)),
w4:s('<path d="M4 18q0-11 20-11t20 11-20 11S4 29 4 18Z M17 28l2 8h10l2-8 M10 11q-3 7 0 14 M24 7v22 M38 11q3 7 0 14"/>',dr(24,43,.55)),
w5:s('<path d="M13 22q-8 0-8-7t8-7q3-5 10-4t9 7q10-1 10 6t-8 5Z"/>',dr(13,31)+dr(25,36)+dr(36,30)+dr(18,42,.6)+dr(33,42,.6)),
w6:s('<path d="M6 9h30v30H10q-4 0-4-4Z M36 16h6v19q0 4-4 4h-3 M11 15h20 M11 21h8 M11 26h8 M11 31h8"/>','<path d="M23 20h9v13h-9z"/>'),
m1:s('<path d="M15 43V31L9 24q-2-4 2-4l6 5V9q0-3 2.500-3T22 9v12-15q0-3 2.500-3T27 6v15-12q0-3 2.500-3T32 9v13-8q0-3 2.500-3T37 14v18L32 43"/>','<path d="M17 13V9q0-3 2.500-3T22 9v4ZM22 10V6q0-3 2.500-3T27 6v4ZM27 13V9q0-3 2.500-3T32 9v4ZM32 18v-4q0-3 2.500-3T37 14v4Z"/>'),
m2:s('<path d="M4 34h40 M6 34V22 M44 34v6 M6 34v6 M10 30q0-6 7-6h20q7 0 7 7 M27 17q6-9 15-13-2 9-11 14l-5 3Z"/>','<circle cx="14" cy="21" r="5"/>'),
m3:s('<path d="M6 8h36v24H24l-9 9v-9H6Z M13 16h9 M13 23h4 M31 16h4 M25 23h10"/>','<path d="M25 13h4v6h-4zM19 20h4v6h-4z"/>'),
m4:s('<path d="M14 42V33q-7-5-6-14Q10 5 25 5t15 15l3 7-4 1q1 9-7 8v6 M25 5l-4 9 6 7-5 8 4 7 M21 14l-8 3 M27 21l9 1 M22 29l-8 2"/>'),
m5:s('<path d="M7 24q17-15 34 0-17 13-34 0Z M7 24q17 6 34 0 M12 30l-3 5 M20 33l-1 6 M28 33l1 6 M36 30l3 5 M32 5h8l-8 8h8 M24 9h4l-4 4h4"/>'),
m6:s('<path d="M24 13Q15 7 4 10v28q11-3 20 3 9-6 20-3V10q-11-3-20 3Z M24 13v28"/>','<path d="M9 16l3-1 1 3-3 1zM38 31l2 1-1 3-3-1z"/>'),
n1:s('<path d="M24 4v40 M7 14l34 20 M41 14L7 34 M19 7l5 5 5-5 M19 41l5-5 5 5 M7 20l7-1-2-7 M41 28l-7 1 2 7 M41 20l-7-1 2-7 M7 28l7 1-2 7"/>',dr(24,25,.9)),
n2:s('<circle cx="24" cy="24" r="10"/><path d="M24 3v6 M24 39v6 M3 24h6 M39 24h6 M9 9l4 4 M35 35l4 4 M39 9l-4 4 M9 39l4-4"/>',dr(24,25,.95)),
n3:s('<path d="M7 24q0-5 6-5h22q6 0 6 5v10q0 5-6 5H13q-6 0-6-5Z M13 27h22"/><circle cx="14" cy="10" r="4.500"/><circle cx="26" cy="7" r="3"/><circle cx="35" cy="12" r="4"/>','<path d="M19 30q5-3 10 1 3 4-4 4t-6-5z"/>'),
n4:s('<path d="M12 5h20l7 7v31H12Z M32 5v7h7 M17 18h16 M17 24h16 M17 30h9 M5 14l38 24"/>',dr(33,35,.8)),
n5:s('<path d="M13 37V5h22v32 M4 37h9 M35 37h9"/><circle cx="30" cy="22" r="1.800"/>','<path d="M10 39q14-5 28 0 7 2 3 4-5 2-10 1-4 2-10 0-7 1-11-1-4-2 0-4z"/>'),
n6:s('<path d="M39 18A16 16 0 0 0 10 16 M9 30a16 16 0 0 0 29 2 M40 8v10H30 M8 40V30h10"/>',dr(24,25,1.25)),
drop:'<svg viewBox="0 0 40 46"><path d="M20 2C29 15 35 21 35 30A15 15 0 0 1 5 30C5 21 11 15 20 2Z" fill="#3a44a8" stroke="#0e1030" stroke-width="2"/><path d="M12 28q0 8 7 10" fill="none" stroke="#c9d0ff" stroke-width="3" stroke-linecap="round"/></svg>',
pause:s('<path d="M17 10v28 M31 10v28" stroke-width="6"/>'),play:s('','<path d="M14 8l26 16-26 16z"/>'),fast:s('','<path d="M6 10l18 14L6 38zM25 10l18 14-18 14z"/>'),
menu:s('<path d="M9 14h30 M9 24h30 M9 34h30" stroke-width="3.500"/>'),x:s('<path d="M14 14l20 20 M34 14L14 34" stroke-width="3.500"/>')}})();
