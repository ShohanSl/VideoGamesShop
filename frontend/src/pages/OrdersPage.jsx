import { useState } from "react";
import { Alert, Anchor, Badge, Button, Card, Group, Stack, Text, Title } from "@mantine/core";
import { Link } from "react-router-dom";
import { useMyOrdersQuery } from "@/api/shopQueries";
import { useAppState } from "@/app/state/appStateContext";
import { SectionCard } from "@/components/ui/SectionCard";
import { formatDate, formatPrice } from "@/utils/format";

const STATUS_META = {
    PENDING: { label: "Ожидает оплаты", color: "yellow" },
    PAID: { label: "Оплачен", color: "green" },
    CANCELLED: { label: "Отменён", color: "gray" }
};

export function OrdersPage() {
    const ordersQuery = useMyOrdersQuery(true);
    const { payOrder, cancelOrder } = useAppState();
    const [activeOrderId, setActiveOrderId] = useState(null);
    const [actionError, setActionError] = useState("");

    if (ordersQuery.isPending) {
        return (
            <SectionCard title="Мои заказы">
                <Text c="dimmed" ta="center">Загрузка...</Text>
            </SectionCard>
        );
    }

    if (ordersQuery.isError) {
        return (
            <SectionCard title="Мои заказы">
                <Text c="red" ta="center">{ordersQuery.error?.message || "Не удалось загрузить заказы."}</Text>
            </SectionCard>
        );
    }

    const orders = ordersQuery.data || [];

    async function handlePay(orderId) {
        setActiveOrderId(orderId);
        setActionError("");
        try {
            await payOrder(orderId);
        } catch (error) {
            setActionError(error.message);
        } finally {
            setActiveOrderId(null);
        }
    }

    async function handleCancel(orderId) {
        setActiveOrderId(orderId);
        setActionError("");
        try {
            await cancelOrder(orderId);
        } catch (error) {
            setActionError(error.message);
        } finally {
            setActiveOrderId(null);
        }
    }

    return (
        <SectionCard title="Мои заказы">
            {actionError ? <Alert color="red" mb="md">{actionError}</Alert> : null}
            {!orders.length ? (
                <Card withBorder radius="xl" p="xl">
                    <Stack align="center" gap="sm">
                        <Text c="dimmed" ta="center">Заказов пока нет.</Text>
                        <Button component={Link} to="/catalog" variant="light">
                            Выбрать игры в каталоге
                        </Button>
                    </Stack>
                </Card>
            ) : (
                <Stack gap="md">
                    {orders.map((order) => {
                        const meta = STATUS_META[order.status] || { label: order.status, color: "blue" };
                        const isBusy = activeOrderId === order.id;

                        return (
                            <Card key={order.id} withBorder radius="xl" p="lg">
                                <Stack gap="sm">
                                    <Group justify="space-between" align="center">
                                        <Group gap="sm">
                                            <Title order={4}>{`Заказ #${order.id}`}</Title>
                                            <Badge color={meta.color} variant="light" radius="xl">
                                                {meta.label}
                                            </Badge>
                                        </Group>
                                        <Group gap="md">
                                            <Text c="dimmed" size="sm">
                                                {`Создан: ${formatDate(order.createdAt)}`}
                                            </Text>
                                            {order.paidAt ? (
                                                <Text c="dimmed" size="sm">
                                                    {`Оплачен: ${formatDate(order.paidAt)}`}
                                                </Text>
                                            ) : null}
                                            <Text fw={700} size="lg">{formatPrice(order.totalAmount)}</Text>
                                        </Group>
                                    </Group>

                                    <Stack gap={6}>
                                        {(order.items || []).map((item) => (
                                            <Group key={item.id} justify="space-between">
                                                {item.gameId ? (
                                                    <Anchor component={Link} to={`/games/${item.gameId}`}>
                                                        {item.gameTitle}
                                                    </Anchor>
                                                ) : (
                                                    <Text>{item.gameTitle}</Text>
                                                )}
                                                <Text c="dimmed">{formatPrice(item.unitPrice)}</Text>
                                            </Group>
                                        ))}
                                    </Stack>

                                    {order.status === "PENDING" ? (
                                        <Group justify="flex-end" gap="sm" mt="xs">
                                            <Button
                                                variant="subtle"
                                                color="red"
                                                loading={isBusy}
                                                onClick={() => void handleCancel(order.id)}
                                            >
                                                Отменить
                                            </Button>
                                            <Button
                                                color="green"
                                                loading={isBusy}
                                                onClick={() => void handlePay(order.id)}
                                            >
                                                Оплатить
                                            </Button>
                                        </Group>
                                    ) : null}
                                </Stack>
                            </Card>
                        );
                    })}
                </Stack>
            )}
        </SectionCard>
    );
}
