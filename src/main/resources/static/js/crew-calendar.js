'use strict';
for (const panel of document.querySelectorAll('.agenda')) {
    const find = selector => panel.querySelector(selector);
    const rows = Array.from(panel.querySelectorAll('.call'));
    if (!rows.length) continue;
    const grid = find('.month-grid');
    const active = row => !['POSTPONED','CANCELLED'].includes(row.dataset.state);
    const now = new Date();
    const first = rows.find(r => active(r) && new Date(r.dataset.end) > now) || rows[rows.length-1];
    const month = new Date(first.dataset.start);
    month.setDate(1);
    month.setHours(0,0,0,0);
    const same = (a,b) => a.toDateString() === b.toDateString();
    function matches(row,day) {
        const tomorrow = new Date(day);
        tomorrow.setDate(day.getDate()+1);
        return new Date(row.dataset.start)<tomorrow && new Date(row.dataset.end)>day;
    }
    function filter(day) {
        let count = 0;
        for (const row of rows) {
            row.hidden = day ? !matches(row,day) :
                new Date(row.dataset.start)>=new Date(month.getFullYear(),month.getMonth()+1,1) || new Date(row.dataset.end)<=month;
            if (!row.hidden) count++;
        }
        find('.day-tools strong').textContent = day ? day.toLocaleDateString('tr-TR',{day:'numeric',month:'long',weekday:'long'}) : 'Bu ay · '+count+' kayıt';
        find('.no-shoot').hidden = count>0;
        for (const btn of grid.querySelectorAll('button'))
            btn.setAttribute('aria-pressed',String(Boolean(day && Number(btn.textContent)===day.getDate())));
    }
    function draw() {
        grid.replaceChildren();
        find('.month-bar strong').textContent=month.toLocaleDateString('tr-TR',{month:'long',year:'numeric'});
        for(const name of ['Pzt','Sal','Çar','Per','Cum','Cmt','Paz']) {
            const el=document.createElement('span'); el.textContent=name;grid.append(el);
        }
        for(let i=0;i<(month.getDay()+6)%7;i++) grid.append(document.createElement('span'));
        const last=new Date(month.getFullYear(),month.getMonth()+1,0).getDate();
        for(let i=1;i<=last;i++) {
            const day=new Date(month);day.setDate(i);
            const entries=rows.filter(r=>matches(r,day));
            const btn=document.createElement('button');
            btn.type='button';btn.textContent=i;
            btn.setAttribute('aria-label',day.toLocaleDateString('tr-TR')+', '+entries.length+' kayıt');
            if(entries.length) btn.className=entries.some(active)?'booked':'changed';
            if(same(day,now)) btn.setAttribute('aria-current','date');
            btn.onclick=()=>filter(day);
            grid.append(btn);
        }
        filter(null);
    }
    panel.querySelectorAll('.month-bar button').forEach((btn,i)=>{
        btn.onclick=()=>{month.setMonth(month.getMonth()+(i?1:-1));draw();};
    });
    find('.day-tools button').onclick=()=>filter(null);
    draw();
    find('.month-panel').hidden=false;
    find('.day-tools').hidden=false;
}
