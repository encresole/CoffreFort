package view.composants;

import java.awt.Container;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridBagLayoutInfo;

/**
 * Un {@link GridBagLayout} qui reste « souple » quand la place manque.
 * <p>
 * Par défaut, dès que le conteneur est un peu plus petit que prévu, GridBagLayout abandonne
 * les tailles préférées et passe aux tailles minimales : les titres disparaissent et les champs
 * s'écrasent. Ici on garde toujours les tailles préférées, et c'est le surplus (ou le manque)
 * de place qui est réparti selon les poids, comme quand il y a assez de place.
 */
public class GrilleSouple extends GridBagLayout {
	private static final long serialVersionUID = 1L;

	@Override
	protected GridBagLayoutInfo getLayoutInfo(Container parent, int sizeflag) {
		return super.getLayoutInfo(parent, PREFERREDSIZE);
	}

	@Override
	public Dimension minimumLayoutSize(Container parent) {
		Dimension d = preferredLayoutSize(parent);
		return new Dimension(Math.min(d.width, 200), d.height);
	}
}
