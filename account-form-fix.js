let accountSaveInProgress=false;

function accountSaveButton(form){
  return form.querySelector('button.primary:not([type]), button.primary[type="submit"]');
}

function saveAccount(e,kind){
  e.preventDefault();
  if(accountSaveInProgress||e.__accountSaved)return;
  e.__accountSaved=true;
  accountSaveInProgress=true;
  const form=e.target,button=accountSaveButton(form);
  if(button){button.disabled=true;button.textContent='Guardando…';}
  const isPayable=kind==='payable';
  const key=isPayable?'payables':'receivables';
  const current=data[key]||[];
  const values=Object.fromEntries(new FormData(form));
  const old=current.find(item=>item.id===values.id);
  const payments=old?.payments||[];
  const record={...old,...values,id:values.id||id(),amount:num(values.amount),payments,createdAt:old?.createdAt||today()};
  const paid=payments.reduce((sum,item)=>sum+num(item.amount),0);
  if(!record.name.trim()||record.amount<=0){
    alert('Completa el nombre y un valor mayor que cero.');
    accountSaveInProgress=false;
    if(button){button.disabled=false;button.textContent='Guardar';}
    return;
  }
  if(record.amount<paid){
    alert('El valor total no puede ser menor que los abonos registrados.');
    accountSaveInProgress=false;
    if(button){button.disabled=false;button.textContent='Guardar';}
    return;
  }
  data[key]=[...current.filter(item=>item.id!==record.id),record];
  save();
  closeModal();
  page=isPayable?'payables':'receivables';
  render();
  setTimeout(()=>{accountSaveInProgress=false;},0);
}

window.savePayable=e=>saveAccount(e,'payable');
window.saveReceivable=e=>saveAccount(e,'receivable');

function whatsappUrl(phone,text){
  let digits=String(phone||'').replace(/\D/g,'');
  if(digits.startsWith('00'))digits=digits.slice(2);
  if(digits.length===10)digits='57'+digits;
  return digits
    ? 'https://wa.me/'+digits+'?text='+encodeURIComponent(text)
    : 'https://api.whatsapp.com/send?text='+encodeURIComponent(text);
}

window.sendPayableWhatsApp=(pid,paymentId)=>{
  const details=payableReceiptData(pid,paymentId);
  window.open(whatsappUrl(details.p.phone,details.text),'_blank','noopener');
};

window.sendWhatsApp=(rid,paymentId)=>{
  const details=receiptData(rid,paymentId);
  window.open(whatsappUrl(details.r.phone,details.text),'_blank','noopener');
};
