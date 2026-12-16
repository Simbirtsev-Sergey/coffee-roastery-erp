import { useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, Input, InputNumber, Modal, Select, Table, Tag } from 'antd'
import type { PackagingSpecification } from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import {
    PRODUCTION_STATUS_LABELS, completePackagingTask, createPackagingTask, getPackagingTask,
    type CompletePackagingTask, type NewPackagingTask, type PackagingDetails, type PackagingRequirement,
    type PackagingTask, type ProductionLot,
} from '../api/production'
import { DECIMAL_STEP, decimalPlacesRule, positiveDecimalRule } from '../forms/decimalInput'

interface Props {
    tasks: PackagingTask[]
    lots: ProductionLot[]
    specifications: PackagingSpecification[]
    reload: () => void
}

export default function PackagingTasksCard({ tasks, lots, specifications, reload }: Props) {
    const [createForm] = Form.useForm<NewPackagingTask>()
    const [completeForm] = Form.useForm<CompletePackagingTask>()
    const [selected, setSelected] = useState<PackagingDetails | null>(null)
    const [openingId, setOpeningId] = useState<number | null>(null)
    const [saving, setSaving] = useState(false)
    const { message } = App.useApp()

    const openTask = async (id: number) => {
        setOpeningId(id)
        try {
            const task = await getPackagingTask(id)
            completeForm.resetFields()
            setSelected(task)
        } catch (error) {
            message.error(getErrorMessage(error, 'Не удалось открыть задание'))
        } finally {
            setOpeningId(null)
        }
    }

    const submit = async (save: () => Promise<void>, onSuccess: () => void, success: string) => {
        setSaving(true)
        try {
            await save()
            onSuccess()
            reload()
            message.success(success)
        } catch (error) {
            message.error(getErrorMessage(error, 'Не удалось сохранить задание'))
        } finally {
            setSaving(false)
        }
    }

    const lotOptions = lots.filter((lot) => Number(lot.available) > 0
        && selected?.requirements.some((requirement) => requirement.itemId === lot.itemId))
        .map((lot) => ({ value: lot.id, label: `${lot.itemName} · ${lot.number} (${lot.available} ${lot.unit})` }))
    const canComplete = selected?.task.status === 'CREATED'

    return (
        <Flex vertical gap="middle">
            <Card title="Новое задание на фасовку">
                {!specifications.length && (
                    <Alert type="info" showIcon title="Нужна готовая продукция со спецификацией фасовки"
                           style={{ marginBottom: 16 }} />
                )}
                <Form form={createForm} layout="vertical" disabled={saving}
                      onFinish={(request) => submit(() => createPackagingTask(request), () => createForm.resetFields(), 'Задание создано')}>
                    <Flex align="end" gap="middle" wrap="wrap">
                        <Form.Item name="finishedItemId" label="Готовая продукция" rules={[{ required: true }]}>
                            <Select style={{ width: 280 }} options={specifications.map(({ finishedItemId, finishedItemName }) => ({
                                value: finishedItemId, label: finishedItemName,
                            }))} />
                        </Form.Item>
                        <Form.Item name="plannedPacks" label="Плановое количество упаковок" rules={[{ required: true }]}>
                            <InputNumber min={1} max={999999999999} precision={0} style={{ width: '100%' }} />
                        </Form.Item>
                        <Form.Item>
                            <Button type="primary" htmlType="submit" disabled={!specifications.length}>Создать задание</Button>
                        </Form.Item>
                    </Flex>
                </Form>
            </Card>
            <Card title="Задания на фасовку">
                <Table<PackagingTask> rowKey="id" size="small" dataSource={tasks} scroll={{ x: 'max-content' }}
                    columns={[
                        { title: 'Номер', dataIndex: 'id' },
                        { title: 'Готовая продукция', dataIndex: 'finishedItemName' },
                        { title: 'План, упаковок', dataIndex: 'plannedPacks' },
                        { title: 'Факт, упаковок', render: (_, task) => task.actualPacks ?? '—' },
                        { title: 'Статус', render: (_, task) => <Tag>{PRODUCTION_STATUS_LABELS[task.status]}</Tag> },
                        { title: 'Выпущенная партия', render: (_, task) => task.outputLotNumber ?? '—' },
                        { title: 'Действие', render: (_, task) => (
                            <Button size="small" loading={openingId === task.id} disabled={openingId !== null || saving}
                                    onClick={() => openTask(task.id)}>Просмотр</Button>
                        ) },
                    ]}
                />
            </Card>
            <Modal title={selected && `Фасовка №${selected.task.id} · ${selected.task.finishedItemName}`}
                   forceRender width={800} open={selected !== null} onCancel={() => { if (!saving) setSelected(null) }}
                   confirmLoading={saving} okText="Завершить" cancelText={canComplete ? 'Отмена' : 'Закрыть'}
                   okButtonProps={{ disabled: !lotOptions.length }}
                   footer={canComplete ? undefined : (_, { CancelBtn }) => <CancelBtn />}
                   onOk={() => completeForm.submit()}>
                {selected && (
                    <>
                        <Table<PackagingRequirement> rowKey="itemId" size="small" pagination={false}
                            dataSource={selected.requirements}
                            columns={[
                                { title: 'Номенклатура', dataIndex: 'itemName' },
                                { title: 'Норма на упаковку', dataIndex: 'quantity' },
                                { title: 'Плановый расход', dataIndex: 'plannedQuantity' },
                                { title: 'Ед. изм.', dataIndex: 'unit' },
                            ]}
                        />
                        {selected.task.expiresOn && <p>Партия годна до {selected.task.expiresOn}</p>}
                    </>
                )}
                <div hidden={!canComplete} style={{ marginTop: 16 }}>
                    <Form form={completeForm} layout="vertical" initialValues={{ lines: [{}] }}
                          disabled={saving} onFinish={(request) => {
                            if (selected) return submit(() => completePackagingTask(selected.task.id, request),
                                () => setSelected(null), 'Фасовка завершена')
                          }}>
                        <Flex gap="middle" wrap="wrap">
                            <Form.Item name="actualPacks" label="Фактическое количество упаковок" rules={[{ required: true }]}>
                                <InputNumber min={1} max={999999999999} precision={0} style={{ width: '100%' }} />
                            </Form.Item>
                            <Form.Item name="expiresOn" label="Годен до" rules={[{ required: true }]}>
                                <Input type="date" />
                            </Form.Item>
                        </Flex>
                        <Form.List name="lines">
                            {(fields, { add, remove }) => (
                                <>
                                    {fields.map(({ key, name }) => (
                                        <Flex key={key} align="end" gap="small" wrap="wrap">
                                            <Form.Item name={[name, 'lotId']} label="Использованная партия" rules={[{ required: true }]}
                                                       style={{ flex: '1 1 270px' }}>
                                                <Select options={lotOptions} />
                                            </Form.Item>
                                            <Form.Item name={[name, 'quantity']} label="Количество из партии" rules={[{ required: true }, decimalPlacesRule, positiveDecimalRule]}>
                                                <InputNumber stringMode min="0" step={DECIMAL_STEP} style={{ width: '100%' }} />
                                            </Form.Item>
                                            {fields.length > 1 && <Form.Item><Button onClick={() => remove(name)}>Убрать</Button></Form.Item>}
                                        </Flex>
                                    ))}
                                    <Button onClick={() => add()}>Добавить партию</Button>
                                </>
                            )}
                        </Form.List>
                    </Form>
                </div>
            </Modal>
        </Flex>
    )
}
