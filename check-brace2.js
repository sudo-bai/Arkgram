const fs=require('fs');
const p='TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java';
const s=fs.readFileSync(p,'utf8');
const lines=s.split('\n');
let i=0,d=0,line=1,mode='code',stack=[];
const n=s.length;
while(i<n){
  const c=s[i], c2=s.slice(i,i+2);
  if(mode==='code'&&c==='\n'){line++;i++;continue;}
  if(mode==='line'){ if(c==='\n'){mode='code';line++;} i++; continue;}
  if(mode==='block'){ if(c2==='*/'){mode='code';i+=2;continue;} if(c==='\n')line++; i++; continue;}
  if(mode==='str'){ if(c==='\\'){i+=2;continue;} if(c==='"')mode='code'; i++; continue;}
  if(mode==='chr'){ if(c==='\\'){i+=2;continue;} if(c==="'")mode='code'; i++; continue;}
  if(c2==='//'){mode='line';i+=2;continue;}
  if(c2==='/*'){mode='block';i+=2;continue;}
  if(c==='"'){mode='str';i++;continue;}
  if(c==="'"){mode='chr';i++;continue;}
  if(c==='{'){d++;stack.push(line);i++;continue;}
  if(c==='}'){d--;stack.pop();i++;continue;}
  i++;
}
console.log('final depth',d,'stack size',stack.length);
console.log('remaining open braces at lines:', stack.join(', '));
for(const L of stack){ for(let k=L-1;k<Math.min(L+2,lines.length);k++) console.log(String(k+1).padStart(6)+': '+lines[k]); console.log('---'); }
