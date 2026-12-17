import { useEffect, useState } from 'react'
import { Alert, Button, Spin, Tabs } from 'antd'
import { getCatalog, getPackagingSpecifications, getRoastDegrees } from '../api/catalogs'
import { getErrorMessage } from '../api/errors'
import { getPackagingTasks, getProductionLots, getRoastingTasks } from '../api/production'
import PackagingTasksCard from './PackagingTasksCard'
import RoastingTasksCard from './RoastingTasksCard'

async function loadProduction(signal: AbortSignal) {
    const [catalog, degrees, specifications, lots, roasting, packaging] = await Promise.all([
        getCatalog(signal), getRoastDegrees(signal), getPackagingSpecifications(signal),
        getProductionLots(signal), getRoastingTasks(signal), getPackagingTasks(signal),
    ])
    return { catalog, degrees, specifications, lots, roasting, packaging }
}

export default function ProductionPage() {
    const [data, setData] = useState<Awaited<ReturnType<typeof loadProduction>> | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [revision, setRevision] = useState(0)
    const reload = () => setRevision((value) => value + 1)

    useEffect(() => {
        const controller = new AbortController()
        loadProduction(controller.signal)
            .then((result) => {
                if (!controller.signal.aborted) {
                    setData(result)
                    setError(null)
                }
            })
            .catch((cause: unknown) => {
                if (!controller.signal.aborted) setError(getErrorMessage(cause, 'Не удалось загрузить задания'))
            })
        return () => controller.abort()
    }, [revision])

    return (
        <>
            {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }}
                             action={<Button size="small" onClick={reload}>Повторить</Button>} />}
            {!data && !error && <Spin />}
            {data && <Tabs items={[
                { key: 'roasting', label: 'Обжарка', children: (
                    <RoastingTasksCard tasks={data.roasting} degrees={data.degrees} lots={data.lots}
                                       items={data.catalog.items} reload={reload} />
                ) },
                { key: 'packaging', label: 'Фасовка', children: (
                    <PackagingTasksCard tasks={data.packaging} specifications={data.specifications}
                                         lots={data.lots} reload={reload} />
                ) },
            ]} />}
        </>
    )
}
