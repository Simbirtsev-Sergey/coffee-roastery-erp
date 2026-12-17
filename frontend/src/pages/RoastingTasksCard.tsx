import { useState } from 'react'
import { Alert, App, Button, Card, Flex, Form, InputNumber, Modal, Select, Space, Table, Tag } from 'antd'
import type { CatalogItem, RoastDegree } from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import {
    PRODUCTION_STATUS_LABELS, completeRoastingTask, createRoastingTask, updateRoastingMass,
    type NewRoastingTask, type ProductionLot, type RoastingActualMass, type RoastingTask,
} from '../api/production'
import { DECIMAL_STEP, decimalPlacesRule, positiveDecimalRule } from '../forms/decimalInput'

interface Props {
    tasks: RoastingTask[]
    lots: ProductionLot[]
    items: CatalogItem[]
    degrees: RoastDegree[]
    reload: () => void
}

export default function RoastingTasksCard({ tasks, lots, items, degrees, reload }: Props) {
    const [createForm] = Form.useForm<NewRoastingTask>()
    const [massForm] = Form.useForm<RoastingActualMass>()
    const [completeForm] = Form.useForm<{ roastedItemId: number }>()
    const [action, setAction] = useState<{ task: RoastingTask, mode: 'mass' | 'complete' } | null>(null)
    const [saving, setSaving] = useState(false)
    const { message } = App.useApp()

    const greenLots = lots.filter(({ category }) => category === 'GREEN_COFFEE')
    const roastedItems = items.filter(({ category }) => category === 'ROASTED_COFFEE')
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

    const openMass = (task: RoastingTask) => {
        massForm.setFieldsValue({ actualGreenKg: task.actualGreenKg, actualRoastedKg: task.actualRoastedKg })
        setAction({ task, mode: 'mass' })
    }

    const openComplete = (task: RoastingTask) => {
        completeForm.resetFields()
        setAction({ task, mode: 'complete' })
    }

    return (
        <Flex vertical gap="middle">
            <Card title="Новое задание на обжарку">
                {(!greenLots.length || !degrees.length) && (
                    <Alert type="info" showIcon title="Нужны партия зелёного кофе в производстве и степень обжарки"
                           style={{ marginBottom: 16 }} />
                )}
                <Form form={createForm} layout="vertical" disabled={saving}
                      onFinish={(request) => submit(() => createRoastingTask(request), () => createForm.resetFields(), 'Задание создано')}>
                    <Flex align="end" gap="middle" wrap="wrap">
                        <Form.Item name="greenLotId" label="Партия зелёного кофе" rules={[{ required: true }]}>
                            <Select style={{ width: 300 }} options={greenLots.map((lot) => ({
                                value: lot.id, label: `${lot.itemName} · ${lot.number} (${lot.available} ${lot.unit})`,
                            }))} />
                        </Form.Item>
                        <Form.Item name="roastDegreeId" label="Степень обжарки" rules={[{ required: true }]}>
                            <Select style={{ width: 210 }} options={degrees.map((degree) => ({
                                value: degree.id, label: `${degree.name} (${degree.lossPercent}%)`,
                            }))} />
                        </Form.Item>
                        <Form.Item name="plannedGreenKg" label="Плановая масса, кг" rules={[{ required: true }, decimalPlacesRule, positiveDecimalRule]}>
                            <InputNumber stringMode min="0" step={DECIMAL_STEP} style={{ width: 150 }} />
                        </Form.Item>
                        <Form.Item>
                            <Button type="primary" htmlType="submit" disabled={!greenLots.length || !degrees.length}>
                                Создать задание
                            </Button>
                        </Form.Item>
                    </Flex>
                </Form>
            </Card>
            <Card title="Задания на обжарку">
                <Table<RoastingTask> rowKey="id" size="small" dataSource={tasks} scroll={{ x: 'max-content' }}
                    columns={[
                        { title: 'Номер', dataIndex: 'id' },
                        { title: 'Партия зелёного кофе', render: (_, task) => `${task.greenCoffeeName} · ${task.greenLotNumber}` },
                        { title: 'Степень', dataIndex: 'roastDegree' },
                        { title: 'Норматив, %', dataIndex: 'lossPercent' },
                        { title: 'План до / после, кг', render: (_, task) => `${task.plannedGreenKg} / ${task.plannedRoastedKg}` },
                        { title: 'Факт до / после, кг', render: (_, task) => `${task.actualGreenKg ?? '—'} / ${task.actualRoastedKg ?? '—'}` },
                        { title: 'Ужарка, %', render: (_, task) => task.actualLossPercent ?? '—' },
                        { title: 'Статус', render: (_, task) => <Tag>{PRODUCTION_STATUS_LABELS[task.status]}</Tag> },
                        { title: 'Выпущенная партия', render: (_, task) => task.outputLotNumber ?? '—' },
                        { title: 'Действия', render: (_, task) => task.status === 'CREATED' && (
                            <Space wrap>
                                <Button size="small" disabled={saving} onClick={() => openMass(task)}>Указать массу</Button>
                                <Button size="small" disabled={saving || !task.actualGreenKg || !task.actualRoastedKg}
                                        onClick={() => openComplete(task)}>Завершить</Button>
                            </Space>
                        ) },
                    ]}
                />
            </Card>
            <Modal title={action && `${action.mode === 'mass' ? 'Фактическая масса' : 'Завершить обжарку'} №${action.task.id}`}
                   forceRender open={action !== null} onCancel={() => { if (!saving) setAction(null) }}
                   confirmLoading={saving} okText={action?.mode === 'mass' ? 'Сохранить' : 'Завершить'}
                   onOk={() => action?.mode === 'mass' ? massForm.submit() : completeForm.submit()}>
                <div hidden={action?.mode !== 'mass'}>
                    <Form form={massForm} layout="vertical" disabled={saving} onFinish={(request) => {
                        if (action) return submit(() => updateRoastingMass(action.task.id, request),
                            () => setAction(null), 'Масса сохранена')
                    }}>
                        <Form.Item name="actualGreenKg" label="Фактическая масса до обжарки, кг" rules={[decimalPlacesRule, positiveDecimalRule]}>
                            <InputNumber stringMode min="0" step={DECIMAL_STEP} style={{ width: '100%' }} />
                        </Form.Item>
                        <Form.Item name="actualRoastedKg" label="Фактическая масса после обжарки, кг" rules={[decimalPlacesRule, positiveDecimalRule]}>
                            <InputNumber stringMode min="0" step={DECIMAL_STEP} style={{ width: '100%' }} />
                        </Form.Item>
                    </Form>
                </div>
                <div hidden={action?.mode !== 'complete'}>
                    <Form form={completeForm} layout="vertical" disabled={saving} onFinish={({ roastedItemId }) => {
                        if (action) return submit(() => completeRoastingTask(action.task.id, roastedItemId),
                            () => setAction(null), 'Обжарка завершена')
                    }}>
                        <Form.Item name="roastedItemId" label="Обжаренный кофе" rules={[{ required: true }]}>
                            <Select options={roastedItems.map(({ id, name, unit }) => ({ value: id, label: `${name} (${unit})` }))} />
                        </Form.Item>
                    </Form>
                </div>
            </Modal>
        </Flex>
    )
}
