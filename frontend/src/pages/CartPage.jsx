import { useState } from "react";
import { Alert, Anchor, Button, Card, Group, Stack, Text, Title } from "@mantine/core";
import { Link, useNavigate } from "react-router-dom";
import { useCartQuery } from "@/api/shopQueries";
import { useAppState } from "@/app/state/appStateContext";
import { SectionCard } from "@/components/ui/SectionCard";
import { formatPrice } from "@/utils/format";

export function CartPage() {
    const navigate = useNavigate();
    const cartQuery = useCartQuery(true);
    const { removeFromCart, clearCart, checkoutCart } = useAppState();
    const [submitting, setSubmitting] = useState(false);
    const [removingGameId, setRemovingGameId] = useState(null);
    const [error, setError] = useState("");

    if (cartQuery.isPending) {
        return (
            <SectionCard title="Корзина">
                <Text c="dimmed" ta="center">Загрузка...</Text>
            </SectionCard>
        );
    }

    if (cartQuery.isError) {
        return (
            <SectionCard title="Корзина">
                <Text c="red" ta="center">{cartQuery.error?.message || "Не удалось загрузить корзину."}</Text>
            </SectionCard>
        );
    }

    const cart = cartQuery.data || { items: [], itemCount: 0, totalAmount: 0 };
    const items = cart.items || [];

    async function handleRemove(gameId) {
        setRemovingGameId(gameId);
        setError("");
        try {
            await removeFromCart(gameId);
        } catch (requestError) {
            setError(requestError.message);
        } finally {
            setRemovingGameId(null);
        }
    }

    async function handleClear() {
        setSubmitting(true);
        setError("");
        try {
            await clearCart();
        } catch (requestError) {
            setError(requestError.message);
        } finally {
            setSubmitting(false);
        }
    }

    async function handleCheckout() {
        setSubmitting(true);
        setError("");
        try {
            await checkoutCart();
            navigate("/orders");
        } catch (requestError) {
            setError(requestError.message);
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <SectionCard
            title="Корзина"
            action={items.length > 0 ? (
                <Button variant="subtle" color="red" loading={submitting} onClick={() => void handleClear()}>
                    Очистить корзину
                </Button>
            ) : null}
        >
            {error ? <Alert color="red" mb="md">{error}</Alert> : null}
            {!items.length ? (
                <Card withBorder radius="xl" p="xl">
                    <Stack align="center" gap="sm">
                        <Text c="dimmed" ta="center">Корзина пока пуста.</Text>
                        <Button component={Link} to="/catalog" variant="light">
                            Перейти в каталог
                        </Button>
                    </Stack>
                </Card>
            ) : (
                <Stack gap="md">
                    {items.map((item) => (
                        <Card key={item.gameId} withBorder radius="xl" p="lg">
                            <Group justify="space-between" align="center" wrap="nowrap">
                                <Stack gap={4}>
                                    <Anchor component={Link} to={`/games/${item.gameId}`} fw={700} size="lg">
                                        {item.title}
                                    </Anchor>
                                    <Text c="dimmed" size="sm">
                                        {[item.developerName, item.publisherName].filter(Boolean).join(" • ")}
                                    </Text>
                                </Stack>
                                <Group gap="md" align="center">
                                    <Text fw={700} size="lg">{formatPrice(item.price)}</Text>
                                    <Button
                                        variant="light"
                                        color="red"
                                        loading={removingGameId === item.gameId}
                                        onClick={() => void handleRemove(item.gameId)}
                                    >
                                        Убрать
                                    </Button>
                                </Group>
                            </Group>
                        </Card>
                    ))}

                    <Card withBorder radius="xl" p="lg">
                        <Group justify="space-between" align="center">
                            <Stack gap={2}>
                                <Text c="dimmed" size="sm">{`Товаров в заказе: ${cart.itemCount}`}</Text>
                                <Title order={3}>{`Итого: ${formatPrice(cart.totalAmount)}`}</Title>
                            </Stack>
                            <Button size="md" loading={submitting} onClick={() => void handleCheckout()}>
                                Оформить заказ
                            </Button>
                        </Group>
                    </Card>
                </Stack>
            )}
        </SectionCard>
    );
}
