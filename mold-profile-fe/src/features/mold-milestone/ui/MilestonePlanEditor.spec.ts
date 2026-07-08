import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import type { MilestoneInput } from '@/entities/milestone'
import MilestonePlanEditor from './MilestonePlanEditor.vue'
describe('MilestonePlanEditor', () => {
  it('thêm/xóa dòng cập nhật v-model', async () => {
    const w = mount(MilestonePlanEditor, { props: { modelValue: [], 'onUpdate:modelValue': (v: unknown) => w.setProps({ modelValue: v as MilestoneInput[] }) } })
    await w.find('[data-testid="add-milestone"]').trigger('click')
    expect((w.props('modelValue') as unknown[]).length).toBe(1)
  })
  it('rỗng → hiện gợi ý', () => {
    const w = mount(MilestonePlanEditor, { props: { modelValue: [] } })
    expect(w.text()).toContain('Chưa có mốc')
  })
})
