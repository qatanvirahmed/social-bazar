import { chunkArray, parsePagesCsv } from '../src/utils/csvParser';

describe('CSV Bulk Import Helper', () => {
  test('parses valid rows and detects normalized in-file duplicates', () => {
    const csv = [
      'name,category,facebookUrl,description,isSponsored,isEmerging',
      '"Dhaka Fashion House",Clothing,https://m.facebook.com/DhakaFashion/?fbclid=123,"Trendy wear",true,false',
      'Dhaka Fashion Dup,Clothing,http://fb.com/dhakafashion/,Dup row,false,true',
      'Bad Entry,Food,https://instagram.com/notfb,Invalid host,false,false',
      'Sylhet Tea Co,Food,https://www.facebook.com/sylhetteaco/,Organic tea,false,true',
    ].join('\n');

    const results = parsePagesCsv(csv);
    expect(results).toHaveLength(4);
    expect(results[0].status).toBe('valid');
    expect(results[0].normalizedFbKey).toBe('dhakafashion');
    expect(results[0].data?.isSponsored).toBe(true);
    expect(results[1].status).toBe('duplicate_in_csv');
    expect(results[2].status).toBe('invalid');
    expect(results[3].status).toBe('valid');
    expect(results[3].data?.isEmerging).toBe(true);
  });

  test('chunks items accurately for 400-write Firestore batches', () => {
    const items = Array.from({ length: 450 }, (_, i) => i);
    const chunks = chunkArray(items, 200);
    expect(chunks.map((c) => c.length)).toEqual([200, 200, 50]);
  });
});
