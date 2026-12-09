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

// Estos botones usan el compartido nativo del dispositivo para adjuntar el PNG.
window.sendPayableWhatsApp=(pid,paymentId)=>{
  shareAccountImage(payableImageDetails(pid,paymentId),'mi-bolsillo-por-pagar');
};

window.sendWhatsApp=(rid,paymentId)=>{
  shareAccountImage(receivableImageDetails(rid,paymentId),'mi-bolsillo-por-cobrar');
};
