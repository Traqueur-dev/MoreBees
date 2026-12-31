package fr.traqueur.morebees.hooks;

/**
 * A hook whose plugin loads its items after the startup, and reloads the recipes once they are there.
 */
interface LateItems {

    boolean areItemsLoaded();
}
