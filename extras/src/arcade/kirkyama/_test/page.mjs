// Patchwork War in a real page: a quick match between two of the new groups, and the adventure's first step. Called by scripts/gamestest.mjs.
export default async (p, name, shot) => {
  const bad = [];
  for (const [a, b, k] of [[1, 2, 'kn-an'], [3, 4, 'dv-eg'], [5, 6, 'sm-no'], [7, 0, 'ro-sw']]) {
    await p.evaluate(([a, b]) => { title(); Sim.buff = [{ hp: 1, hit: 1 }, { hp: 1, hit: 1 }]; fight = -3; mode = 'edit'; random(a, b, 1400); home(true); start(); eye.d = 16; }, [a, b]); await p.waitForTimeout(2600); await shot(k);
  }
  await p.evaluate(() => { keep.run = null; newRun(); }); await p.waitForTimeout(900); await shot('adventure');
  const n = await p.evaluate(() => document.querySelectorAll('#cards button').length); console.log('     ' + name + ' adventure cards ' + n); if (n !== 4) bad.push('adventure should show 4 cards');
  await p.evaluate(() => { title(); open(-1); grp = 2; edit(); }); await p.waitForTimeout(500); await shot('angels');
  return bad;
};
