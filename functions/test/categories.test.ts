import { test } from 'node:test';
import assert from 'node:assert/strict';
import { CUSTOM_COLORS, checkNewCategory, expenseAudit, type ExpenseFields } from '../src/rules.js';

test('a new category gets a cleaned name and a free colour and icon', () => {
  assert.deepEqual(checkNewCategory({ name: '  Shopping   trips ', colorKey: 'green', iconKey: 'bag' }, []), {
    name: 'Shopping trips',
    colorKey: 'green',
    iconKey: 'bag',
  });
});

test('names must be new, short and not a default', () => {
  assert.equal(checkNewCategory({ name: ' ', colorKey: 'green', iconKey: 'bag' }, []), 'Give the category a name.');
  assert.match(String(checkNewCategory({ name: 'x'.repeat(21), colorKey: 'green', iconKey: 'bag' }, [])), /under 20/);
  assert.match(String(checkNewCategory({ name: 'food', colorKey: 'green', iconKey: 'bag' }, [])), /already/);
  const existing = [{ name: 'Gifts', colorKey: 'cyan', iconKey: 'gift' }];
  assert.match(String(checkNewCategory({ name: 'GIFTS', colorKey: 'green', iconKey: 'bag' }, existing)), /already/);
});

test('colours and icons already used are refused, unknown ones too', () => {
  const existing = [{ name: 'Gifts', colorKey: 'cyan', iconKey: 'gift' }];
  assert.match(String(checkNewCategory({ name: 'A', colorKey: 'cyan', iconKey: 'bag' }, existing)), /colour/);
  assert.match(String(checkNewCategory({ name: 'A', colorKey: 'green', iconKey: 'gift' }, existing)), /icon/);
  assert.equal(checkNewCategory({ name: 'A', colorKey: 'fuel', iconKey: 'bag' }, []), 'Pick a colour.');
  assert.equal(checkNewCategory({ name: 'A', colorKey: 'green', iconKey: 'bed' }, []), 'Pick an icon.');
});

test('at most one custom category per custom colour', () => {
  const full = CUSTOM_COLORS.map((c, i) => ({ name: `C${i}`, colorKey: c, iconKey: `i${i}` }));
  assert.match(String(checkNewCategory({ name: 'New', colorKey: 'green', iconKey: 'bag' }, full)), /most categories/);
});

const expense: ExpenseFields = {
  paidBy: 'a',
  amountMinor: 1000,
  categoryId: 'food',
  note: 'Lunch',
  participants: ['a', 'b'],
  deleted: false,
  createdAtDevice: 5,
  updatedAtDevice: null,
};

test('audit: add, soft delete and nothing for a hard delete', () => {
  assert.deepEqual(expenseAudit(undefined, expense), { type: 'expense_added', actorUid: 'a', deviceAt: 5 });
  assert.deepEqual(expenseAudit(expense, { ...expense, deleted: true, updatedAtDevice: 9 }), {
    type: 'expense_deleted',
    actorUid: 'a',
    deviceAt: 9,
  });
  assert.equal(expenseAudit(expense, undefined), null);
});

test('audit: edits keep old and new values; reordering participants is not an edit', () => {
  const edited = { ...expense, amountMinor: 1500, participants: ['a'], updatedAtDevice: 7 };
  assert.deepEqual(expenseAudit(expense, edited), {
    type: 'expense_edited',
    actorUid: 'a',
    deviceAt: 7,
    changes: {
      amountMinor: { oldValue: 1000, newValue: 1500 },
      participants: { oldValue: ['a', 'b'], newValue: ['a'] },
    },
  });
  assert.equal(expenseAudit(expense, { ...expense, participants: ['b', 'a'], updatedAtDevice: 8 }), null);
});
