import { useState } from "react";
import { Alert, Anchor, Badge, Button, Card, Group, SimpleGrid, Stack, Text, Title } from "@mantine/core";
import { Link, useParams } from "react-router-dom";
import {
    useCartQuery,
    useCategoriesQuery,
    useDeveloperQuery,
    useGameQuery,
    useMyOrdersQuery,
    useMyProfileQuery,
    usePublishersQuery,
    usePublisherQuery,
    useUserQuery
} from "@/api/shopQueries";
import { useSession } from "@/app/session/SessionContext";
import { useAppState } from "@/app/state/appStateContext";
import { CatalogIconButton, CatalogPanel } from "@/components/catalog/CatalogPanel";
import { shopApi } from "@/api/shopApi";
import { SectionCard } from "@/components/ui/SectionCard";
import { formatDate, formatPrice } from "@/utils/format";

function EmptyState({ text }) {
    return (
        <SectionCard>
            <Text c="dimmed" ta="center">{text}</Text>
        </SectionCard>
    );
}

function InfoCard({ title, children }) {
    return (
        <Card withBorder radius="xl" p="lg">
            <Stack gap="sm">
                <Title order={3}>{title}</Title>
                {children}
            </Stack>
        </Card>
    );
}

function QueryState({ isPending, isError, error, emptyText, children }) {
    if (isPending) {
        return <EmptyState text="Загрузка..." />;
    }

    if (isError) {
        return <EmptyState text={error.message} />;
    }

    if (!children) {
        return <EmptyState text={emptyText} />;
    }

    return children;
}

export function GameDetailsPage() {
    const { gameId } = useParams();
    const { isUser } = useSession();
    const { addToCart, removeFromCart } = useAppState();
    const [busy, setBusy] = useState(false);
    const [actionError, setActionError] = useState("");
    const query = useGameQuery(gameId);
    const currentUserQuery = useMyProfileQuery(isUser);
    const cartQuery = useCartQuery(isUser);
    const ordersQuery = useMyOrdersQuery(isUser);
    const game = query.data;
    const isOwnedByCurrentUser = isUser
        && Boolean(currentUserQuery.data?.games?.some((item) => item.id === game?.id));
    const isInCart = isUser
        && Boolean(cartQuery.data?.items?.some((item) => item.gameId === game?.id));
    const isInPendingOrder = isUser && Boolean(
        (ordersQuery.data || [])
            .filter((order) => order.status === "PENDING")
            .some((order) => (order.items || []).some((item) => item.gameId === game?.id))
    );

    async function handleAddToCart() {
        if (!game) {
            return;
        }
        setBusy(true);
        setActionError("");
        try {
            await addToCart(game.id);
        } catch (error) {
            setActionError(error.message);
        } finally {
            setBusy(false);
        }
    }

    async function handleRemoveFromCart() {
        if (!game) {
            return;
        }
        setBusy(true);
        setActionError("");
        try {
            await removeFromCart(game.id);
        } catch (error) {
            setActionError(error.message);
        } finally {
            setBusy(false);
        }
    }

    let gameAction = null;
    if (isUser) {
        if (isOwnedByCurrentUser) {
            gameAction = <Badge variant="light" color="green" radius="xl">В библиотеке</Badge>;
        } else if (isInPendingOrder) {
            gameAction = (
                <Button component={Link} to="/orders" variant="light" color="yellow">
                    Ожидает оплаты
                </Button>
            );
        } else if (isInCart) {
            gameAction = (
                <Group gap="xs">
                    <Button component={Link} to="/cart" variant="light">
                        Перейти в корзину
                    </Button>
                    <Button variant="subtle" color="red" loading={busy} onClick={() => void handleRemoveFromCart()}>
                        Убрать
                    </Button>
                </Group>
            );
        } else {
            gameAction = <Button loading={busy} onClick={() => void handleAddToCart()}>В корзину</Button>;
        }
    }

    return (
        <QueryState
            isPending={query.isPending}
            isError={query.isError}
            error={query.error}
            emptyText="Игра не найдена."
        >
            {game ? (
                <SectionCard
                    title={game.title}
                    action={(
                        <Group gap="sm" align="center">
                            <Text fw={700} size="xl">{formatPrice(game.price)}</Text>
                            {gameAction}
                        </Group>
                    )}
                >
                    {actionError ? <Alert color="red" mb="md">{actionError}</Alert> : null}
                    <SimpleGrid cols={{ base: 1, md: 2 }} spacing="lg">
                        <InfoCard title="Основная информация">
                            <Text>{game.description}</Text>
                            <Text c="dimmed">Дата релиза: {formatDate(game.releaseDate)}</Text>
                            <Text>
                                Разработчик: <Anchor component={Link} to={`/developers/${game.developerId}`}>{game.developerName}</Anchor>
                            </Text>
                            <Text>
                                Издатель: <Anchor component={Link} to={`/publishers/${game.publisherId}`}>{game.publisherName}</Anchor>
                            </Text>
                        </InfoCard>
                        <InfoCard title="Категории">
                            <Group gap="xs">
                                {(game.categories || []).map((category) => (
                                    <Badge key={category.id} variant="light" radius="xl">{category.name}</Badge>
                                ))}
                            </Group>
                        </InfoCard>
                    </SimpleGrid>
                </SectionCard>
            ) : null}
        </QueryState>
    );
}

export function DeveloperDetailsPage() {
    const { developerId } = useParams();
    const query = useDeveloperQuery(developerId);
    const developer = query.data;

    return (
        <QueryState
            isPending={query.isPending}
            isError={query.isError}
            error={query.error}
            emptyText="Разработчик не найден."
        >
            {developer ? (
                <SectionCard title={developer.name}>
                    <SimpleGrid cols={{ base: 1, md: 2 }} spacing="lg">
                        <InfoCard title="Информация">
                            <Text c="dimmed">Страна: {developer.country}</Text>
                            <Text c="dimmed">Дата основания: {formatDate(developer.foundedDate)}</Text>
                        </InfoCard>
                        <InfoCard title="Игры разработчика">
                            <Stack gap="xs">
                                {(developer.games || []).map((game) => (
                                    <Anchor key={game.id} component={Link} to={`/games/${game.id}`}>{game.title}</Anchor>
                                ))}
                            </Stack>
                        </InfoCard>
                    </SimpleGrid>
                </SectionCard>
            ) : null}
        </QueryState>
    );
}

export function PublisherDetailsPage() {
    const { publisherId } = useParams();
    const query = usePublisherQuery(publisherId);
    const publisher = query.data;

    return (
        <QueryState
            isPending={query.isPending}
            isError={query.isError}
            error={query.error}
            emptyText="Издатель не найден."
        >
            {publisher ? (
                <SectionCard title={publisher.name}>
                    <SimpleGrid cols={{ base: 1, md: 2 }} spacing="lg">
                        <InfoCard title="Информация">
                            <Text c="dimmed">Страна: {publisher.country}</Text>
                            <Text c="dimmed">Дата основания: {formatDate(publisher.foundedDate)}</Text>
                        </InfoCard>
                        <InfoCard title="Игры издателя">
                            <Stack gap="xs">
                                {(publisher.games || []).map((game) => (
                                    <Anchor key={game.id} component={Link} to={`/games/${game.id}`}>{game.title}</Anchor>
                                ))}
                            </Stack>
                        </InfoCard>
                    </SimpleGrid>
                </SectionCard>
            ) : null}
        </QueryState>
    );
}

export function UserDetailsPage() {
    const { userId } = useParams();
    const { addGameToLibrary, removeGameFromLibrary } = useAppState();
    const [catalogOpen, setCatalogOpen] = useState(false);
    const userQuery = useUserQuery(userId);
    const { data: categories = [] } = useCategoriesQuery();
    const { data: publishers = [] } = usePublishersQuery();
    const user = userQuery.data;
    const excludedGameIds = (user?.games || []).map((game) => game.id);

    return (
        <QueryState
            isPending={userQuery.isPending}
            isError={userQuery.isError}
            error={userQuery.error}
            emptyText="Пользователь не найден."
        >
            {user ? (
                <SectionCard title={user.username} action={<Text c="dimmed">Игр в библиотеке: {user.games.length}</Text>}>
                    <SimpleGrid cols={{ base: 1, xl: catalogOpen ? 2 : 1 }} spacing="lg">
                        <Card withBorder radius="xl" p="lg">
                            <CatalogPanel
                                title="Библиотека"
                                games={user.games}
                                categories={categories}
                                publishers={publishers}
                                showFilters={false}
                                emptyText="Библиотека пока пуста."
                                gameHrefBuilder={(id) => `/games/${id}`}
                                trailingAction={!catalogOpen ? (
                                    <CatalogIconButton label="Открыть каталог" onClick={() => setCatalogOpen(true)} />
                                ) : null}
                                actionRenderer={(game) => (
                                    <Button color="red" variant="light" onClick={() => void removeGameFromLibrary(user.id, game.id)}>
                                        Удалить
                                    </Button>
                                )}
                            />
                        </Card>
                        {catalogOpen ? (
                            <Card withBorder radius="xl" p="lg">
                                <CatalogPanel
                                    title="Каталог"
                                    games={[]}
                                    categories={categories}
                                    publishers={publishers}
                                    compact
                                    pageSize={10}
                                    queryKeyPrefix={["management-user-catalog", Number(user.id)]}
                                    remoteFetch={(filters, page, size) => shopApi.getGames({
                                        ...filters,
                                        excludedGameIds
                                    }, page, size)}
                                    emptyText="Все игры уже добавлены в библиотеку."
                                    gameHrefBuilder={(id) => `/games/${id}`}
                                    leadingAction={<CatalogIconButton icon="close" label="Закрыть каталог" onClick={() => setCatalogOpen(false)} />}
                                    actionRenderer={(game) => (
                                        <Button onClick={() => void addGameToLibrary(user.id, game.id)}>Добавить</Button>
                                    )}
                                />
                            </Card>
                        ) : null}
                    </SimpleGrid>
                </SectionCard>
            ) : null}
        </QueryState>
    );
}
