import {preview,workbook} from './equipmentWorkbook';

self.onmessage=async ({data})=>{
  try {
    const result=data.buffer ? await preview(data.buffer,data.refs) : await workbook(data.refs,data.records);
    self.postMessage({result});
  } catch(error) {self.postMessage({error:(error as Error).message});}
};
