import { useQueryClient } from "@tanstack/react-query";
import { shopApi } from "@/api/shopApi";
import { shopKeys } from "@/api/shopQueries";
import { AppStateContext } from "@/app/state/appStateContext";

async function invalidateQueries(queryClient, keys) {
    await Promise.all(keys.map((queryKey) => queryClient.invalidateQueries({ queryKey })));
}

export function AppStateProvider({ children }) {
    const queryClient = useQueryClient();

    async function createGame(payload) {
        const data = await shopApi.createGame(payload);
        await invalidateQueries(queryClient, [
            ["catalog"],
            ["management-games"],
            ["user-catalog"],
            ["admin-user-catalog"],
            ["game"],
            ["developer"],
            ["publisher"],
            ["user"]
        ]);
        return data;
    }

    async function updateGame(gameId, payload) {
        const data = await shopApi.updateGame(gameId, payload);
        await invalidateQueries(queryClient, [
            ["catalog"],
            ["management-games"],
            ["user-catalog"],
            ["admin-user-catalog"],
            shopKeys.game(gameId),
            ["developer"],
            ["publisher"],
            ["user"]
        ]);
        return data;
    }

    async function deleteGame(gameId) {
        await shopApi.deleteGame(gameId);
        await invalidateQueries(queryClient, [
            ["catalog"],
            ["management-games"],
            ["user-catalog"],
            ["admin-user-catalog"],
            ["game"],
            ["developer"],
            ["publisher"],
            ["user"]
        ]);
    }

    async function createDeveloper(payload) {
        const data = await shopApi.createDeveloper(payload);
        await invalidateQueries(queryClient, [
            shopKeys.developers,
            ["developer"],
            ["catalog"],
            ["management-games"]
        ]);
        return data;
    }

    async function updateDeveloper(developerId, payload) {
        const data = await shopApi.updateDeveloper(developerId, payload);
        await invalidateQueries(queryClient, [
            shopKeys.developers,
            shopKeys.developer(developerId),
            ["catalog"],
            ["management-games"]
        ]);
        return data;
    }

    async function createDeveloperWithGames(payload) {
        const data = await shopApi.createDeveloperWithGames(payload);
        await invalidateQueries(queryClient, [
            shopKeys.developers,
            ["developer"],
            ["catalog"],
            ["management-games"],
            ["publisher"],
            ["user"]
        ]);
        return data;
    }

    async function deleteDeveloper(developerId) {
        await shopApi.deleteDeveloper(developerId);
        await invalidateQueries(queryClient, [
            shopKeys.developers,
            ["developer"],
            ["catalog"],
            ["management-games"],
            ["user"]
        ]);
    }

    async function createPublisher(payload) {
        const data = await shopApi.createPublisher(payload);
        await invalidateQueries(queryClient, [
            shopKeys.publishers,
            ["publisher"],
            ["catalog"],
            ["management-games"]
        ]);
        return data;
    }

    async function updatePublisher(publisherId, payload) {
        const data = await shopApi.updatePublisher(publisherId, payload);
        await invalidateQueries(queryClient, [
            shopKeys.publishers,
            shopKeys.publisher(publisherId),
            ["catalog"],
            ["management-games"]
        ]);
        return data;
    }

    async function deletePublisher(publisherId) {
        await shopApi.deletePublisher(publisherId);
        await invalidateQueries(queryClient, [
            shopKeys.publishers,
            ["publisher"],
            ["catalog"],
            ["management-games"],
            ["user"]
        ]);
    }

    async function createCategory(payload) {
        const data = await shopApi.createCategory(payload);
        await invalidateQueries(queryClient, [
            shopKeys.categories,
            ["catalog"],
            ["management-games"],
            ["game"],
            ["user"]
        ]);
        return data;
    }

    async function updateCategory(categoryId, payload) {
        const data = await shopApi.updateCategory(categoryId, payload);
        await invalidateQueries(queryClient, [
            shopKeys.categories,
            ["catalog"],
            ["management-games"],
            ["game"],
            ["user"]
        ]);
        return data;
    }

    async function deleteCategory(categoryId) {
        await shopApi.deleteCategory(categoryId);
        await invalidateQueries(queryClient, [
            shopKeys.categories,
            ["catalog"],
            ["management-games"],
            ["game"],
            ["user"]
        ]);
    }

    async function createUser(payload) {
        const data = await shopApi.createUser(payload);
        await invalidateQueries(queryClient, [shopKeys.users]);
        return data;
    }

    async function updateUser(userId, payload) {
        const data = await shopApi.updateUser(userId, payload);
        await invalidateQueries(queryClient, [
            shopKeys.users,
            shopKeys.user(userId)
        ]);
        return data;
    }

    async function deleteUser(userId) {
        await shopApi.deleteUser(userId);
        await invalidateQueries(queryClient, [
            shopKeys.users,
            ["user"]
        ]);
    }

    async function addGameToLibrary(userId, gameId) {
        await shopApi.addGameToUser(userId, gameId);
        await invalidateQueries(queryClient, [
            shopKeys.user(userId),
            shopKeys.cart,
            ["user-catalog", userId],
            ["management-user-catalog", userId]
        ]);
    }

    async function removeGameFromLibrary(userId, gameId) {
        await shopApi.removeGameFromUser(userId, gameId);
        await invalidateQueries(queryClient, [
            shopKeys.user(userId),
            ["user-catalog", userId],
            ["management-user-catalog", userId]
        ]);
    }

    async function addToCart(gameId) {
        const cart = await shopApi.addToCart(gameId);
        queryClient.setQueryData(shopKeys.cart, cart);
        return cart;
    }

    async function removeFromCart(gameId) {
        const cart = await shopApi.removeFromCart(gameId);
        queryClient.setQueryData(shopKeys.cart, cart);
        return cart;
    }

    async function clearCart() {
        await shopApi.clearCart();
        await invalidateQueries(queryClient, [shopKeys.cart]);
    }

    async function checkoutCart() {
        const order = await shopApi.checkoutCart();
        await invalidateQueries(queryClient, [shopKeys.cart, shopKeys.myOrders]);
        return order;
    }

    async function payOrder(orderId) {
        const order = await shopApi.payOrder(orderId);
        await invalidateQueries(queryClient, [
            shopKeys.myOrders,
            shopKeys.myProfile,
            shopKeys.cart,
            ["user"]
        ]);
        return order;
    }

    async function cancelOrder(orderId) {
        const order = await shopApi.cancelOrder(orderId);
        await invalidateQueries(queryClient, [shopKeys.myOrders]);
        return order;
    }

    const value = {
        createGame,
        updateGame,
        deleteGame,
        createDeveloper,
        updateDeveloper,
        createDeveloperWithGames,
        deleteDeveloper,
        createPublisher,
        updatePublisher,
        deletePublisher,
        createCategory,
        updateCategory,
        deleteCategory,
        createUser,
        updateUser,
        deleteUser,
        addGameToLibrary,
        removeGameFromLibrary,
        addToCart,
        removeFromCart,
        clearCart,
        checkoutCart,
        payOrder,
        cancelOrder
    };

    return <AppStateContext.Provider value={value}>{children}</AppStateContext.Provider>;
}
