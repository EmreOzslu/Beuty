const fs=require('node:fs'),path=require('node:path'),crypto=require('node:crypto');
const read=f=>fs.readFileSync(path.join(__dirname,f),'utf8');
const style=read('style.css'), model=read('model.js'), app=read('app.js');
const sum=s=>"'sha256-"+crypto.createHash('sha256').update(s).digest('base64')+"'";
const html=read('index.html').replace("script-src 'self'; style-src 'self'","script-src "+sum(model)+" "+sum(app)+"; style-src "+sum(style))
.replace(/<link rel="stylesheet" href="\.\/style\.css"><script defer src="\.\/model\.js"><\/script><script defer src="\.\/app\.js"><\/script>/,
  '<style>'+style+'</style>')
.replace('</body>','<script>'+model+'</script><script>'+app+'</script></body>');
if(html.includes('src="./app.js"'))throw Error('Standalone build did not inline the JS.');
fs.writeFileSync(path.join(__dirname,'Beuty.html'),html);
