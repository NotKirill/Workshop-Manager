// README GIF: add an item with its dependencies, open it, go back to the library
const ITEM_LINK = 'https://steamcommunity.com/sharedfiles/filedetails/?id=2995193002';
const ITEM_TITLE = 'Calamity: Wrath of the Gods';
const NEW_ITEMS = 4; // the item and its dependencies that the showcase data doesn't have yet

export const scene = {
  output: 'docs/images/add-items.gif',
  async play({ page, wait, click, moveTo, settle, previewsReady, record, pause, cutUntil }) {
    const itemId = new URL(ITEM_LINK).searchParams.get('id');
    const newItem = page.getByRole('main').getByRole('link').filter({ hasText: ITEM_TITLE }).first();

    await record();
    await wait(1000);
    await click(page.getByRole('button', { name: 'Add items' }));
    await wait(700);
    const links = page.getByRole('dialog').getByRole('textbox');
    await click(links);
    await wait(350);
    await links.fill(ITEM_LINK);
    await wait(700);
    await click(page.getByText('Also add required items'));
    await wait(500);
    await click(page.getByRole('button', { name: /^Add \d+ item/ }));
    // Steam may be slow. "Close" comes with the results and stays (the toast doesn't)
    const close = page.getByRole('dialog').getByText('Close', { exact: true });
    await wait(700);
    await cutUntil(() => close.isVisible(), 'Steam is slow to answer');
    await wait(2000);
    await click(close);
    await wait(800);

    await cutUntil(() => previewsReady('original:' + itemId, 1), 'Item preview not stored yet');
    await click(newItem);
    await page.waitForURL('**/items/**');
    await cutUntil(() => page.getByRole('heading', { name: ITEM_TITLE }).isVisible(), 'Item page still loading');
    await settle();
    await wait(1000);
    await cutUntil(() => previewsReady('', NEW_ITEMS), 'Dependency previews not stored yet');

    await click(page.getByRole('main').getByRole('link', { name: 'Library', exact: true }));
    await page.waitForURL('**/library**');
    await settle();
    await wait(900);
    await moveTo(newItem);
    await wait(2300);
    await pause();
  },
};
