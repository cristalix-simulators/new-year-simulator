package dev.jhonnik.newyear.artifact.persistence;

import dev.jhonnik.newyear.artifact.Artifact;
import dev.matswuuu.simulator.game.persistent.IdentifiableGameObjectDocument;
import dev.matswuuu.simulator.stat.persistent.StatDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@EqualsAndHashCode(callSuper = true)
public class ArtifactDocument extends IdentifiableGameObjectDocument<Artifact> {

    private Set<StatDocument<?>> stats = new LinkedHashSet<>();
    private boolean selected;
    private boolean locked;

    @Override
    protected void write(Artifact artifact) {
        super.write(artifact);
        stats = artifact.getRawStats().stream()
                .map(StatDocument::from)
                .collect(Collectors.toSet());
        selected = artifact.isSelected();
        locked = artifact.isLocked();
    }

    @Override
    protected Artifact read() {
        return new Artifact();
    }

    @Override
    protected void bind(Artifact artifact) {
        artifact.setId(getId());
        artifact.setName(getName());
        if (stats != null) {
            artifact.setRawStats(stats.stream()
                    .map(StatDocument::to)
                    .collect(Collectors.toSet()));
        }
        artifact.setSelected(selected);
        artifact.setLocked(locked);
    }
}
