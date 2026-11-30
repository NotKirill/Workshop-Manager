// The landing page's screenshot: the library with one game picked, so its groups and tags show next to the cards
const GAME = "Garry's Mod"; // the most organized game of the showcase data

export const scene = {
  output: 'frontend/public/images/library.webp',
  async play({ page, settle, still }) {
    // The tree comes before the cards, whose game badges carry the same name
    await page.getByRole('main').getByText(GAME, { exact: true }).first().click();
    await page.waitForURL('**/library?game=*');
    await settle();
    await still();
  },
};
