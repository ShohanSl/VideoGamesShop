import { useMemo, useState } from "react";
import { Alert, Badge, Button, Card, Group, Text } from "@mantine/core";
import { Link } from "react-router-dom";
import { shopApi } from "@/api/shopApi";
import {
    useCartQuery,
    useCategoriesQuery,
    useMyOrdersQuery,
    useMyProfileQuery,
    usePublishersQuery
} from "@/api/shopQueries";
import { useSession } from "@/app/session/SessionContext";
import { useAppState } from "@/app/state/appStateContext";
import { CatalogPanel } from "@/components/catalog/CatalogPanel";
import { SectionCard } from "@/components/ui/SectionCard";

function CatalogLayout({ actionRenderer, banner }) {
    const { data: categories = [] } = useCategoriesQuery();
    const { data: publishers = [] } = usePublishersQuery();

    return (
        <SectionCard title="Каталог">
            {banner}
            <Card withBorder radius="xl" p="lg">
                <CatalogPanel
                    title={null}
                    games={[]}
                    categories={categories}
                    publishers={publishers}
                    pageSize={10}
                    remoteFetch={shopApi.getGames}
                    gameHrefBuilder={(gameId) => `/games/${gameId}`}
                    actionRenderer={actionRenderer}
                />
            </Card>
        </SectionCard>
    );
}

export function CatalogPage() {
    const { isUser } = useSession();
    const { addToCart, removeFromCart } = useAppState();
    const profileQuery = useMyProfileQuery(isUser);
    const cartQuery = useCartQuery(isUser);
    const ordersQuery = useMyOrdersQuery(isUser);
    const [pendingGameId, setPendingGameId] = useState(null);
    const [actionError, setActionError] = useState("");

    const ownedGameIds = useMemo(
        () => new Set((profileQuery.data?.games || []).map((game) => game.id)),
        [profileQuery.data]
    );
    const cartGameIds = useMemo(
        () => new Set((cartQuery.data?.items || []).map((item) => item.gameId)),
        [cartQuery.data]
    );
    const pendingOrderGameIds = useMemo(() => {
        const ids = new Set();
        (ordersQuery.data || [])
            .filter((order) => order.status === "PENDING")
            .forEach((order) => (order.items || []).forEach((item) => {
                if (item.gameId) {
                    ids.add(item.gameId);
                }
            }));
        return ids;
    }, [ordersQuery.data]);

    async function handleAddToCart(gameId) {
        setPendingGameId(gameId);
        setActionError("");
        try {
            await addToCart(gameId);
        } catch (error) {
            setActionError(error.message);
        } finally {
            setPendingGameId(null);
        }
    }

    async function handleRemoveFromCart(gameId) {
        setPendingGameId(gameId);
        setActionError("");
        try {
            await removeFromCart(gameId);
        } catch (error) {
            setActionError(error.message);
        } finally {
            setPendingGameId(null);
        }
    }

    const actionRenderer = isUser ? (game) => {
        if (ownedGameIds.has(game.id)) {
            return <Badge variant="light" color="green" radius="xl">В библиотеке</Badge>;
        }
        if (pendingOrderGameIds.has(game.id)) {
            return (
                <Button component={Link} to="/orders" variant="light" color="yellow" size="xs">
                    Ожидает оплаты
                </Button>
            );
        }
        if (cartGameIds.has(game.id)) {
            return (
                <Group gap="xs">
                    <Button component={Link} to="/cart" variant="light" size="xs">
                        В корзине
                    </Button>
                    <Button
                        variant="subtle"
                        color="red"
                        size="xs"
                        loading={pendingGameId === game.id}
                        onClick={() => void handleRemoveFromCart(game.id)}
                    >
                        Убрать
                    </Button>
                </Group>
            );
        }
        return (
            <Button
                loading={pendingGameId === game.id}
                onClick={() => void handleAddToCart(game.id)}
            >
                В корзину
            </Button>
        );
    } : undefined;

    const banner = actionError
        ? <Alert color="red" mb="md">{actionError}</Alert>
        : null;

    return <CatalogLayout actionRenderer={actionRenderer} banner={banner} />;
}

export function LibraryPage() {
    const profileQuery = useMyProfileQuery(true);

    if (profileQuery.isPending) {
        return (
            <SectionCard title="Библиотека">
                <Text c="dimmed" ta="center">Загрузка...</Text>
            </SectionCard>
        );
    }

    if (profileQuery.isError || !profileQuery.data) {
        return (
            <SectionCard title="Библиотека">
                <Text c="red" ta="center">{profileQuery.error?.message || "Пользователь не найден."}</Text>
            </SectionCard>
        );
    }

    return (
        <SectionCard title="Библиотека">
            <Card withBorder radius="xl" p="lg">
                <CatalogPanel
                    title={null}
                    games={profileQuery.data.games || []}
                    categories={[]}
                    publishers={[]}
                    showFilters={false}
                    pageSize={10}
                    gameHrefBuilder={(gameId) => `/games/${gameId}`}
                    emptyText="Библиотека пока пуста."
                />
            </Card>
        </SectionCard>
    );
}
