const fs=require('fs');
const p='TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java';
const s=fs.readFileSync(p,'utf8');
const lines=s.split('\n');
let d=0; const depthAt=[];
const re=/^\s*public\s+(?!(static|final|abstract|synchronized|native|strictfp|default|class|interface|enum|record|void|boolean|byte|char|short|int|long|float|double|@|[A-Z]))/;
for(let idx=0; idx<lines.length; idx++){
  depthAt[idx]=d;
  const line=lines[idx];
  let mode=null;
  for(let i=0;i<line.length;i++){
    const c=line[i], c2=line.slice(i,i+2);
    if(mode==='line')break;
    if(mode==='block'){ if(c2==='*/'){mode=null;i++;} continue; }
    if(mode==='str'){ if(c==='\\'){i++;continue;} if(c==='"')mode=null; continue; }
    if(mode==='chr'){ if(c==='\\'){i++;continue;} if(c==="'")mode=null; continue; }
    if(c2==='//')break;
    if(c2==='/*'){mode='block';i++;continue;}
    if(c==='"'){mode='str';continue;}
    if(c==="'"){mode='chr';continue;}
    if(c==='{')d++;
    else if(c==='}')d--;
  }
}
const out=[];
for(let idx=0; idx<lines.length; idx++){
  if(re.test(lines[idx])) out.push(`${idx+1}  depth=${depthAt[idx]}  ${lines[idx].trim().slice(0,110)}`);
}
console.log('candidates',out.length);
console.log('--- depth>=2 (likely inside method body) ---');
out.filter(x=>!x.includes('depth=1 ')).forEach(x=>console.log(x));
