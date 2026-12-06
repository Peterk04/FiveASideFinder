# FiveASideFinder

## UML Class Diagram

```mermaid
classDiagram
    %% Show the pitch data, the JSON store and the classes that share it.
    class Pitch {
        Long id
        String name
        String description
        Double latitude
        Double longitude
        String surface
        Boolean floodlights
        String? imageUri
        validate()
    }

    class PitchMemStore {
        File file
        ArrayList~Pitch~ pitches
        AtomicLong lastId
        findAll() List~Pitch~
        findOne(id: Long) Pitch?
        create(pitch: Pitch)
        update(pitch: Pitch) Boolean
        delete(id: Long) Boolean
        load()
        save()
    }

    class MainApp {
        PitchMemStore pitches
    }

    class OnPitchListener {
        <<interface>>
        onPitchClick(pitch: Pitch)
        onPitchLongClick(pitch: Pitch) Boolean
    }

    class PitchAdapter {
        List~Pitch~ pitches
        OnPitchListener listener
        updatePitches(newPitches: List~Pitch~)
    }

    MainApp --> PitchMemStore : shared store
    PitchMemStore --> Pitch : stores pitches
    PitchAdapter --> Pitch : shows pitches
    PitchAdapter --> OnPitchListener : tap and hold
```
