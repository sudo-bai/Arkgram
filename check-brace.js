const fs=require('fs');
const p='TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java';
const s=fs.readFileSync(p,'utf8');
let i=0,d=0,line=1,firstZero=null,depthStack=[];
const n=s.length;
let mode='code';
while(i<n){
  const c=s[i], c2=s.slice(i,i+2);
  if(c==='\n'){line++;i++;continue;}
  if(mode==='code'){
    if(c2==='//'){mode='line';i+=2;continue;}
    if(c2==='/*'){mode='block';i+=2;continue;}
    if(c==='"'){mode='str';i++;continue;}
    if(c==="'"){mode='chr';i++;continue;}
    if(c==='{'){d++;depthStack.push(line);i++;continue;}
    if(c==='}'){d--;depthStack.pop();if(d===0&&firstZero===null){firstZero=line;}i++;continue;}
    i++;continue;
  }
  if(mode==='line'){ if(c==='\n'){mode='code';line++;} i++; continue;}
  if(mode==='block'){ if(c2==='*/'){mode='code';i+=2;continue;} i++; continue;}
  if(mode==='str'){ if(c==='\\'){i+=2;continue;} if(c==='"'){mode='code';} i++; continue;}
  if(mode==='chr'){ if(c==='\\'){i+=2;continue;} if(c==="'"){mode='code';} i++; continue;}
}
console.log('final depth',d,'firstZeroAtLine',firstZero,'open stack first 5',depthStack.slice(0,5));
